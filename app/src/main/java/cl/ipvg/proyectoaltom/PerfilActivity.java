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
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PerfilActivity extends AppCompatActivity {

    private ImageView ivFotoPerfil;
    private TextView tvNombre, tvCorreo, tvMisPedidos, tvEstadoBicicleta, tvIrACarritoPerfil, tvMetodosPago, tvPanelAdmin;
    private Button btnCerrarSesion;
    private ImageButton btnVolver;
    private FirebaseFirestore db;
    private boolean esInvitado = false;

    // Correo oficial del Administrador ALTOM
    private final String CORREO_ADMIN = "dxxgxr.exe@gmail.com";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil);

        db = FirebaseFirestore.getInstance();

        // 1. Enlazar vistas
        ivFotoPerfil = findViewById(R.id.ivFotoPerfil);
        tvNombre = findViewById(R.id.tvNombre);
        tvCorreo = findViewById(R.id.tvCorreo);
        tvMisPedidos = findViewById(R.id.tvMisPedidos);
        tvEstadoBicicleta = findViewById(R.id.tvEstadoBicicleta);
        tvIrACarritoPerfil = findViewById(R.id.tvIrACarritoPerfil);
        tvMetodosPago = findViewById(R.id.tvMetodosPago);
        tvPanelAdmin = findViewById(R.id.tvPanelAdmin);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        btnVolver = findViewById(R.id.btnVolver);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.isAnonymous()) {
            esInvitado = true;
        }

        // 2. Configurar datos de perfil
        if (!esInvitado && user != null) {
            tvNombre.setText(user.getDisplayName() != null ? user.getDisplayName() : "Usuario ALTOM");
            tvCorreo.setText(user.getEmail() != null ? user.getEmail() : "cuenta.altom@gmail.com");
            btnCerrarSesion.setText("Cerrar Sesión");

            if (user.getPhotoUrl() != null) {
                ivFotoPerfil.setImageTintList(null);
                Glide.with(this)
                        .load(user.getPhotoUrl())
                        .circleCrop()
                        .into(ivFotoPerfil);
            }

            // Gestión de Administrador: visible si coincide con CORREO_ADMIN o con la colección 'trabajadores'
            String emailUsuario = user.getEmail();
            if (emailUsuario != null && emailUsuario.equalsIgnoreCase(CORREO_ADMIN)) {
                habilitarPanelAdmin();
            } else if (emailUsuario != null && !emailUsuario.isEmpty()) {
                db.collection("trabajadores")
                        .whereEqualTo("correo", emailUsuario)
                        .get()
                        .addOnSuccessListener(queryDocumentSnapshots -> {
                            if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                                habilitarPanelAdmin();
                            }
                        })
                        .addOnFailureListener(Throwable::printStackTrace);
            }
        } else {
            tvNombre.setText("Invitado");
            tvCorreo.setText("Inicia sesión para guardar tus pedidos y datos");
            ivFotoPerfil.setImageResource(R.drawable.ic_perfil_blanco);
            btnCerrarSesion.setText("Iniciar Sesión");
        }

        // 3. Listeners de navegación
        if (btnVolver != null) {
            btnVolver.setOnClickListener(v -> finish());
        }

        // Seguimiento de estado de bicicleta (Nicola San Martín)
        if (tvEstadoBicicleta != null) {
            tvEstadoBicicleta.setOnClickListener(v -> {
                if (esInvitado) {
                    Toast.makeText(PerfilActivity.this, "Inicia sesión para ver el estado de tu bicicleta", Toast.LENGTH_SHORT).show();
                } else {
                    startActivity(new Intent(PerfilActivity.this, EstadoActivity.class));
                }
            });
        }

        // Carrito de compras
        if (tvIrACarritoPerfil != null) {
            tvIrACarritoPerfil.setOnClickListener(v -> {
                if (esInvitado) {
                    Toast.makeText(PerfilActivity.this, "Inicia sesión para ver tu carrito", Toast.LENGTH_SHORT).show();
                } else {
                    startActivity(new Intent(PerfilActivity.this, Carrito.class));
                }
            });
        }

        // Historial de pedidos
        if (tvMisPedidos != null) {
            tvMisPedidos.setOnClickListener(v -> {
                if (esInvitado) {
                    Toast.makeText(PerfilActivity.this, "Inicia sesión para ver tu historial de pedidos", Toast.LENGTH_SHORT).show();
                } else {
                    cargarYMostrarPedidos(user);
                }
            });
        }

        // Modal Métodos de pago
        if (tvMetodosPago != null) {
            tvMetodosPago.setOnClickListener(v -> mostrarModalAltom(
                    "Métodos de Pago ALTOM",
                    "Pasarelas y medios disponibles",
                    "• Webpay Plus (Transbank) - Débito Redcompra y CuentaRUT [Simulado en App]\n" +
                    "• Tarjetas de Crédito Bancarias (Visa, Mastercard) [Simulado en App]\n" +
                    "• Mercado Pago Chile / Onepay QR [Simulado en App]\n" +
                    "• Transferencia Bancaria Electrónica\n" +
                    "• Pago presencial POS / Efectivo en taller ALTOM"
            ));
        }

        // Botón Cerrar / Iniciar Sesión
        if (btnCerrarSesion != null) {
            btnCerrarSesion.setOnClickListener(v -> {
                CarritoManager.getInstance().vaciarCarrito();
                FirebaseAuth.getInstance().signOut();

                GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build();
                GoogleSignIn.getClient(PerfilActivity.this, gso).signOut().addOnCompleteListener(task -> {
                    Intent intent = new Intent(PerfilActivity.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                });
            });
        }
    }

    private void habilitarPanelAdmin() {
        if (tvPanelAdmin != null) {
            tvPanelAdmin.setVisibility(View.VISIBLE);
            tvPanelAdmin.setOnClickListener(v ->
                    startActivity(new Intent(PerfilActivity.this, AdminActivity.class))
            );
        }
    }

    @SuppressWarnings("unchecked")
    private void cargarYMostrarPedidos(FirebaseUser user) {
        String uid = (user != null) ? user.getUid() : "invitado_demo";

        Toast.makeText(this, "Buscando tus pedidos...", Toast.LENGTH_SHORT).show();

        db.collection("pedidos")
                .whereEqualTo("usuarioId", uid)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        StringBuilder detalle = new StringBuilder();
                        int contador = 1;
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            String estado = doc.getString("estado") != null ? doc.getString("estado") : "Pendiente";
                            String orden = doc.getString("ordenCompra");
                            String auth = doc.getString("codigoAutorizacion");
                            String metodo = doc.getString("metodoPago");
                            double total = doc.getDouble("total") != null ? doc.getDouble("total") : 0.0;

                            detalle.append("Pedido #").append(contador++)
                                    .append(orden != null ? " [" + orden + "]" : "")
                                    .append("\nEstado: ").append(estado);

                            if (metodo != null) {
                                detalle.append("\nMedio: ").append(metodo);
                            }
                            if (auth != null) {
                                detalle.append(" | Auth: #").append(auth);
                            }
                            detalle.append("\nServicios:\n");

                            Object itemsObj = doc.get("items");
                            if (itemsObj instanceof List) {
                                for (Object itemObj : (List<?>) itemsObj) {
                                    if (itemObj instanceof Map) {
                                        Map<?, ?> item = (Map<?, ?>) itemObj;
                                        String nombre = item.get("nombre") != null ? String.valueOf(item.get("nombre")) : "Servicio";
                                        long cantidad = item.get("cantidad") instanceof Number ? ((Number) item.get("cantidad")).longValue() : 1L;
                                        detalle.append("   • ").append(nombre).append(" (x").append(cantidad).append(")\n");
                                    }
                                }
                            }
                            detalle.append(String.format(Locale.US, "Total: $%.0f\n\n", total));
                        }
                        mostrarModalAltom(
                                "Mis Pedidos Realizados",
                                queryDocumentSnapshots.size() + " solicitud(es) registrada(s)",
                                detalle.toString().trim()
                        );
                    } else if (!CarritoManager.getInstance().getHistorialPedidos().isEmpty()) {
                        StringBuilder lista = new StringBuilder();
                        double suma = 0;
                        for (Producto p : CarritoManager.getInstance().getHistorialPedidos()) {
                            lista.append("   • ").append(p.getNombre())
                                    .append(" (x").append(p.getCantidad()).append(") - ")
                                    .append(String.format(Locale.US, "$%.0f", p.getSubtotal()))
                                    .append("\n");
                            suma += p.getSubtotal();
                        }
                        lista.append(String.format(Locale.US, "\nEstado: Pagado (Webpay Plus)\nTotal: $%.0f", suma));
                        mostrarModalAltom("Mis Pedidos Realizados", "Historial de la sesión actual", lista.toString().trim());
                    } else {
                        Toast.makeText(PerfilActivity.this, "Aún no tienes pedidos registrados", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    if (!CarritoManager.getInstance().getHistorialPedidos().isEmpty()) {
                        StringBuilder lista = new StringBuilder();
                        double suma = 0;
                        for (Producto p : CarritoManager.getInstance().getHistorialPedidos()) {
                            lista.append("   • ").append(p.getNombre())
                                    .append(" (x").append(p.getCantidad()).append(") - ")
                                    .append(String.format(Locale.US, "$%.0f", p.getSubtotal()))
                                    .append("\n");
                            suma += p.getSubtotal();
                        }
                        lista.append(String.format(Locale.US, "\nEstado: Pagado (Webpay Plus)\nTotal: $%.0f", suma));
                        mostrarModalAltom("Mis Pedidos Realizados", "Historial de la sesión actual", lista.toString().trim());
                    } else {
                        Toast.makeText(PerfilActivity.this, "Aún no tienes pedidos registrados", Toast.LENGTH_SHORT).show();
                    }
                });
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

        TextView tvTitulo = dialog.findViewById(R.id.tvDialogTitulo);
        TextView tvSub = dialog.findViewById(R.id.tvDialogSubtitulo);
        TextView tvBody = dialog.findViewById(R.id.tvDialogContenido);
        Button btnCerrar = dialog.findViewById(R.id.btnDialogCerrar);

        if (tvTitulo != null) tvTitulo.setText(titulo);
        if (tvSub != null) tvSub.setText(subtitulo);
        if (tvBody != null) tvBody.setText(contenido);
        if (btnCerrar != null) btnCerrar.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }
}
