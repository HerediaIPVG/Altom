package cl.ipvg.proyectoaltom;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

public class MainActivity extends AppCompatActivity {

    private ImageButton btnGoogle;
    private Button btnModoDemo;
    private VideoView videoFondo;

    private FirebaseAuth mAuth;
    private GoogleSignInClient mGoogleSignInClient;

    private final ActivityResultLauncher<Intent> googleSignInLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    if (account != null && account.getIdToken() != null) {
                        firebaseAuthWithGoogle(account.getIdToken());
                    } else {
                        Toast.makeText(this, "No se pudo obtener el token", Toast.LENGTH_SHORT).show();
                    }
                } catch (ApiException e) {
                    if (e.getStatusCode() == 10) {
                        Toast.makeText(this, "Error de Google. Usa 'Entrar como Invitado'", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "Inicio de sesión cancelado", Toast.LENGTH_LONG).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        videoFondo = findViewById(R.id.videoFondo);
        String videoPath = "android.resource://" + getPackageName() + "/" + R.raw.fondo;
        Uri uri = Uri.parse(videoPath);
        videoFondo.setVideoURI(uri);
        videoFondo.setOnPreparedListener(mp -> mp.setLooping(true));
        videoFondo.start();

        btnGoogle = findViewById(R.id.btnGoogle);
        btnModoDemo = findViewById(R.id.btnModoDemo);
        mAuth = FirebaseAuth.getInstance();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        btnGoogle.setOnClickListener(v -> iniciarSesionGoogle());

        if (btnModoDemo != null) {
            btnModoDemo.setOnClickListener(v -> entrarComoInvitado());
        }
    }

    private void entrarComoInvitado() {
        mAuth.signInAnonymously()
                .addOnSuccessListener(authResult -> {
                    Toast.makeText(MainActivity.this, "Has entrado como Invitado", Toast.LENGTH_SHORT).show();
                    irAlCatalogo(true);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "Has entrado como Invitado", Toast.LENGTH_SHORT).show();
                    irAlCatalogo(true);
                });
    }

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null && !currentUser.isAnonymous()) {
            irAlCatalogo(false);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (videoFondo != null && !videoFondo.isPlaying()) {
            videoFondo.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (videoFondo != null && videoFondo.isPlaying()) {
            videoFondo.pause();
        }
    }

    private void iniciarSesionGoogle() {
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        googleSignInLauncher.launch(signInIntent);
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        String nombre = (user != null && user.getDisplayName() != null) ? user.getDisplayName() : "";
                        Toast.makeText(MainActivity.this, "Bienvenido " + nombre, Toast.LENGTH_SHORT).show();
                        irAlCatalogo(false);
                    } else {
                        Toast.makeText(MainActivity.this, "Fallo en la autenticación", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void irAlCatalogo(boolean esInvitado) {
        Intent intentCatalogo = new Intent(MainActivity.this, CatalogoActivity.class);
        intentCatalogo.putExtra("ES_INVITADO", esInvitado);
        startActivity(intentCatalogo);
        finish();
    }
}