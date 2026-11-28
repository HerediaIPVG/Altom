package cl.ipvg.proyectoaltom;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pantalla de seguimiento en tiempo real del estado de reparación o mantención de la
 * bicicleta del cliente.
 */
public class EstadoActivity extends AppCompatActivity {

    private TextView tvEstadoActual;
    private TextView tvBicicleta;
    private TextView tvDetalleSeguimiento;
    private TextView tvHistorialEntregas;
    private ProgressBar barraEstadoBicicleta;
    private ImageButton btnVolverEstado;

    private FirebaseFirestore db;
    private ListenerRegistration estadoListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.estadoproducto);

        tvEstadoActual = findViewById(R.id.tvEstadoActual);
        barraEstadoBicicleta = findViewById(R.id.barraEstadoBicicleta);
        tvBicicleta = findViewById(R.id.tvBicicleta);
        tvDetalleSeguimiento = findViewById(R.id.tvDetalleSeguimiento);
        tvHistorialEntregas = findViewById(R.id.tvHistorialEntregas);
        btnVolverEstado = findViewById(R.id.btnVolverEstado);

        if (btnVolverEstado != null) {
            btnVolverEstado.setOnClickListener(v -> finish());
        }

        db = FirebaseFirestore.getInstance();

        FirebaseUser usuarioActual = FirebaseAuth.getInstance().getCurrentUser();

        if (usuarioActual != null && !usuarioActual.isAnonymous()) {
            escucharEstadoBicicleta(usuarioActual.getUid());
        } else {
            Toast.makeText(this, "Inicia sesión con tu cuenta para ver el estado de tu bicicleta", Toast.LENGTH_LONG).show();
            if (tvBicicleta != null) {
                tvBicicleta.setText("Sesión requerida");
            }
            if (tvEstadoActual != null) {
                tvEstadoActual.setText("Inicia sesión para ver el seguimiento.");
            }
            if (tvDetalleSeguimiento != null) {
                tvDetalleSeguimiento.setText("Este apartado se activa al contratar Mantención General o 200hrs Suspensión.");
            }
            if (barraEstadoBicicleta != null) {
                barraEstadoBicicleta.setProgress(0);
            }
        }
    }

    private void escucharEstadoBicicleta(String uidCliente) {
        estadoListener = db.collection("estado")
                .whereEqualTo("clienteId", uidCliente)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Toast.makeText(this, "Error al cargar el estado de reparación", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (snapshots == null || snapshots.isEmpty()) {
                        mostrarSinSeguimiento();
                        return;
                    }

                    List<DocumentSnapshot> docs = new ArrayList<>(snapshots.getDocuments());
                    docs.sort((d1, d2) -> {
                        boolean e1 = Boolean.TRUE.equals(d1.getBoolean("entregada"));
                        boolean e2 = Boolean.TRUE.equals(d2.getBoolean("entregada"));
                        if (e1 != e2) {
                            return e1 ? 1 : -1;
                        }
                        Timestamp t1 = d1.getTimestamp("fechaActualizacion");
                        Timestamp t2 = d2.getTimestamp("fechaActualizacion");
                        long s1 = (t1 != null) ? t1.getSeconds() : 0L;
                        long s2 = (t2 != null) ? t2.getSeconds() : 0L;
                        return Long.compare(s2, s1);
                    });

                    DocumentSnapshot principal = docs.get(0);
                    Long faseLong = principal.getLong("fase");
                    int fase = (faseLong != null) ? faseLong.intValue() : 1;
                    boolean entregada = Boolean.TRUE.equals(principal.getBoolean("entregada")) || fase >= 5;

                    String bicicleta = principal.getString("bicicleta");
                    String ordenCompra = principal.getString("ordenCompra");
                    Timestamp fechaAct = principal.getTimestamp("fechaActualizacion");

                    if (tvBicicleta != null) {
                        tvBicicleta.setText(bicicleta != null && !bicicleta.trim().isEmpty()
                                ? bicicleta
                                : "Bicicleta en Taller ALTOM");
                    }

                    if (tvDetalleSeguimiento != null) {
                        StringBuilder info = new StringBuilder();
                        if (ordenCompra != null && !ordenCompra.isEmpty()) {
                            info.append("Orden: ").append(ordenCompra);
                        }
                        if (fechaAct != null) {
                            String fechaStr = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                                    .format(new Date(fechaAct.toDate().getTime()));
                            if (info.length() > 0) info.append("  •  ");
                            info.append("Actualizado: ").append(fechaStr);
                        }
                        tvDetalleSeguimiento.setText(info.toString());
                        tvDetalleSeguimiento.setVisibility(info.length() > 0 ? View.VISIBLE : View.GONE);
                    }

                    actualizarBarra(fase, entregada);

                    if (tvHistorialEntregas != null) {
                        if (docs.size() > 1) {
                            StringBuilder resumenAdicional = new StringBuilder("Otros servicios registrados:\n");
                            for (int i = 1; i < docs.size(); i++) {
                                DocumentSnapshot extra = docs.get(i);
                                String nomExtra = extra.getString("bicicleta") != null
                                        ? extra.getString("bicicleta")
                                        : "Servicio Taller";
                                boolean entExtra = Boolean.TRUE.equals(extra.getBoolean("entregada"));
                                Long fExtra = extra.getLong("fase");
                                String estExtra = entExtra || (fExtra != null && fExtra >= 5)
                                        ? "Entregada"
                                        : obtenerNombreFase(fExtra != null ? fExtra.intValue() : 1);

                                resumenAdicional.append("• ")
                                        .append(nomExtra)
                                        .append(" — ")
                                        .append(estExtra)
                                        .append("\n");
                            }
                            tvHistorialEntregas.setText(resumenAdicional.toString().trim());
                            tvHistorialEntregas.setVisibility(View.VISIBLE);
                        } else {
                            tvHistorialEntregas.setVisibility(View.GONE);
                        }
                    }
                });
    }

    private void mostrarSinSeguimiento() {
        if (tvBicicleta != null) {
            tvBicicleta.setText("Sin bicicletas en taller");
        }
        if (tvEstadoActual != null) {
            tvEstadoActual.setTextColor(Color.parseColor("#F35600"));
            tvEstadoActual.setText("No tienes bicicletas en el taller actualmente.");
        }
        if (tvDetalleSeguimiento != null) {
            tvDetalleSeguimiento.setText("El seguimiento en vivo se activa al comprar Mantención General o 200hrs Suspensión.");
            tvDetalleSeguimiento.setVisibility(View.VISIBLE);
        }
        if (tvHistorialEntregas != null) {
            tvHistorialEntregas.setVisibility(View.GONE);
        }
        if (barraEstadoBicicleta != null) {
            barraEstadoBicicleta.setProgress(0);
        }
    }

    private void actualizarBarra(int fase, boolean entregada) {
        if (tvEstadoActual == null || barraEstadoBicicleta == null) return;

        if (entregada || fase >= 5) {
            tvEstadoActual.setText("Estado: Entregada");
            tvEstadoActual.setTextColor(Color.parseColor("#2ECC71"));
            barraEstadoBicicleta.setProgress(100);
            barraEstadoBicicleta.setProgressTintList(ColorStateList.valueOf(Color.parseColor("#2ECC71")));
            return;
        }

        tvEstadoActual.setTextColor(Color.parseColor("#F35600"));
        barraEstadoBicicleta.setProgressTintList(ColorStateList.valueOf(Color.parseColor("#F35600")));

        switch (fase) {
            case 1:
                tvEstadoActual.setText("Estado: En espera");
                barraEstadoBicicleta.setProgress(25);
                break;
            case 2:
                tvEstadoActual.setText("Estado: En proceso");
                barraEstadoBicicleta.setProgress(50);
                break;
            case 3:
                tvEstadoActual.setText("Estado: Fase final");
                barraEstadoBicicleta.setProgress(75);
                break;
            case 4:
                tvEstadoActual.setText("Estado: Terminada (lista para el retiro)");
                barraEstadoBicicleta.setProgress(100);
                break;
            default:
                tvEstadoActual.setText("Estado: En espera");
                barraEstadoBicicleta.setProgress(25);
                break;
        }
    }

    private String obtenerNombreFase(int fase) {
        switch (fase) {
            case 1:
                return "En espera";
            case 2:
                return "En proceso";
            case 3:
                return "Fase final";
            case 4:
                return "Terminada (lista para retiro)";
            case 5:
                return "Entregada";
            default:
                return "En espera";
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (estadoListener != null) {
            estadoListener.remove();
        }
    }
}