package cl.ipvg.proyectoaltom;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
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
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PerfilActivity extends AppCompatActivity {

    private ImageView ivFotoPerfil;
    private TextView tvNombre, tvCorreo, tvMisPedidos, tvIrACarritoPerfil, tvMetodosPago;
    private Button btnCerrarSesion;
    private ImageButton btnVolver;
    private FirebaseFirestore db;
    private boolean esInvitado = false;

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
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        btnVolver = findViewById(R.id.btnVolver);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        // COMPROBAR SI ES INVITADO
        if (user == null || user.isAnonymous()) {
            esInvitado = true;
        }

        if (!esInvitado && user != null) {
            tvNombre.setText(user.getDisplayName() != null ? user.getDisplayName() : "Usuario ALTOM");
            tvCorreo.setText(user.getEmail() != null ? user.getEmail() : "cuenta.altom@gmail.com");
            btnCerrarSesion.setText("Cerrar Sesión");

            if (user.getPhotoUrl() != null) {
                Glide.with(this)
                        .load(user.getPhotoUrl())
                        .circleCrop()
                        .into(ivFotoPerfil);
            }
        } else {
            // DISEÑO PARA INVITADOS
            tvNombre.setText("Invitado");
            tvCorreo.setText("Inicia sesión para guardar tus datos");
            ivFotoPerfil.setImageResource(R.drawable.ic_perfil_blanco);
            btnCerrarSesion.setText("Iniciar Sesión"); // Cambiamos el texto del botón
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

        // BLOQUEAMOS LAS COMPRAS PASADAS A LOS INVITADOS
        tvMisPedidos.setOnClickListener(v -> {
            if (esInvitado) {
                Toast.makeText(this, "Inicia sesión para ver tu historial de compras", Toast.LENGTH_SHORT).show();
            } else {
                cargarYMostrarPedidos(user);
            }
        });

        if (tvMetodosPago != null) {
            tvMetodosPago.setOnClickListener(v -> mostrarModalAltom(
                    "Métodos de Pago ALTOM",
                    "Pasarelas y medios disponibles",
                    "• Webpay Plus (Transbank)\n• Tarjetas de Crédito\n• Mercado Pago Chile"
            ));
        }

        // ACCIÓN DEL BOTÓN DEPENDIENDO SI ES INVITADO O USUARIO
        btnCerrarSesion.setOnClickListener(v -> {
            CarritoManager.getInstance().vaciarCarrito();
            FirebaseAuth.getInstance().signOut();

            if (esInvitado) {
                // Si era invitado, solo lo devolvemos al inicio para loguearse
                Intent intent = new Intent(PerfilActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            } else {
                // Si era usuario normal, cerramos su sesión de Google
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

    @SuppressWarnings("unchecked")
    private void cargarYMostrarPedidos(FirebaseUser user) {
        // Tu lógica de siempre...
        Toast.makeText(this, "Buscando tus pedidos...", Toast.LENGTH_SHORT).show();
    }

    private void mostrarModalAltom(String titulo, String subtitulo, String contenido) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_mis_pedidos);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.90),
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }
        dialog.show();
    }
}