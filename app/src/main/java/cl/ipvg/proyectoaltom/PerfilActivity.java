package cl.ipvg.proyectoaltom;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class PerfilActivity extends AppCompatActivity {

    private ImageView ivFotoPerfil;
    private TextView tvNombre, tvCorreo, tvMisPedidos, tvIrACarritoPerfil, tvMetodosPago, tvPanelAdmin;
    private Button btnCerrarSesion;
    private ImageButton btnVolver;
    private FirebaseFirestore db;
    private boolean esInvitado = false;

    // PON TU CORREO DE GOOGLE AQUÍ. SOLO ESTE CORREO VERÁ EL PANEL ADMIN.
    private final String CORREO_ADMIN = "dxxgxr.exe@gmail.com";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil);

        db = FirebaseFirestore.getInstance();

        ivFotoPerfil = findViewById(R.id.ivFotoPerfil);
        tvNombre = findViewById(R.id.tvNombre);
        tvCorreo = findViewById(R.id.tvCorreo);
        tvMisPedidos = findViewById(R.id.tvMisPedidos);
        tvIrACarritoPerfil = findViewById(R.id.tvIrACarritoPerfil);
        tvMetodosPago = findViewById(R.id.tvMetodosPago);
        tvPanelAdmin = findViewById(R.id.tvPanelAdmin); // EL NUEVO BOTÓN
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        btnVolver = findViewById(R.id.btnVolver);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null || user.isAnonymous()) {
            esInvitado = true;
        }

        if (!esInvitado && user != null) {
            tvNombre.setText(user.getDisplayName() != null ? user.getDisplayName() : "Usuario ALTOM");
            tvCorreo.setText(user.getEmail() != null ? user.getEmail() : "cuenta.altom@gmail.com");
            btnCerrarSesion.setText("Cerrar Sesión");

            if (user.getPhotoUrl() != null) {
                Glide.with(this).load(user.getPhotoUrl()).circleCrop().into(ivFotoPerfil);
            }

            // LÓGICA DE ADMINISTRADOR OCULTO
            if (user.getEmail() != null && user.getEmail().equalsIgnoreCase(CORREO_ADMIN)) {
                tvPanelAdmin.setVisibility(View.VISIBLE); // Hacemos visible el botón
                tvPanelAdmin.setOnClickListener(v -> {
                    startActivity(new Intent(PerfilActivity.this, AdminActivity.class));
                });
            }

        } else {
            tvNombre.setText("Invitado");
            tvCorreo.setText("Inicia sesión para guardar tus datos");
            ivFotoPerfil.setImageResource(R.drawable.ic_perfil_blanco);
            btnCerrarSesion.setText("Iniciar Sesión");
        }

        btnVolver.setOnClickListener(v -> finish());

        if (tvIrACarritoPerfil != null) {
            tvIrACarritoPerfil.setOnClickListener(v -> {
                if (esInvitado) {
                    Toast.makeText(this, "Inicia sesión para ver tu carrito", Toast.LENGTH_SHORT).show();
                } else {
                    startActivity(new Intent(PerfilActivity.this, Carrito.class));
                }
            });
        }

        tvMisPedidos.setOnClickListener(v -> {
            if (esInvitado) {
                Toast.makeText(this, "Inicia sesión para ver tu historial", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Buscando tus pedidos...", Toast.LENGTH_SHORT).show();
            }
        });

        if (tvMetodosPago != null) {
            tvMetodosPago.setOnClickListener(v -> mostrarModalAltom());
        }

        btnCerrarSesion.setOnClickListener(v -> {
            CarritoManager.getInstance().vaciarCarrito();
            FirebaseAuth.getInstance().signOut();

            if (esInvitado) {
                Intent intent = new Intent(PerfilActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            } else {
                GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build();
                GoogleSignIn.getClient(PerfilActivity.this, gso).signOut().addOnCompleteListener(task -> {
                    Intent intent = new Intent(PerfilActivity.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                });
            }
        });
    }

    private void mostrarModalAltom() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_mis_pedidos);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.90), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }
}