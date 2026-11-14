package cl.ipvg.proyectoaltom;

import android.os.Bundle;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class EsdadoActivity extends AppCompatActivity  {

    private TextView tvEstadoActual;
    private TextView tvBicicleta; // Opcional, si pusiste un TextView para el nombre de la bici
    private ProgressBar barraEstadoBicicleta;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.estadoproducto); // Verifica que coincida con el nombre de tu XML

        // 1. Vincular vistas del XML (cambia los IDs si les pusiste otro nombre en tu XML)
        tvEstadoActual = findViewById(R.id.tvEstadoActual);
        barraEstadoBicicleta = findViewById(R.id.barraEstadoBicicleta);
        // tvBicicleta = findViewById(R.id.tvBicicleta); // Descomenta si tienes este TextView

        db = FirebaseFirestore.getInstance();

        // 2. Obtener el usuario actual que inició sesión
        FirebaseUser usuarioActual = FirebaseAuth.getInstance().getCurrentUser();

        if (usuarioActual != null) {
            String uidCliente = usuarioActual.getUid();
            escucharEstadoBicicleta(uidCliente);
        } else {
            Toast.makeText(this, "No hay sesión iniciada", Toast.LENGTH_SHORT).show();
        }
    }

    private void escucharEstadoBicicleta(String uidCliente) {
        // Busca en la colección "estado" el documento donde clienteId == uidCliente
        // (Si guardaste el correo en vez del UID, cambia "clienteId" por "clienteEmail" y pasa usuarioActual.getEmail())
        db.collection("estado")
                .whereEqualTo("clienteId", uidCliente)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Toast.makeText(this, "Error al cargar el estado", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (snapshots != null && !snapshots.isEmpty()) {
                        DocumentSnapshot doc = snapshots.getDocuments().get(0);

                        // Lee el campo numérico 'fase' (1 a 4)
                        Long faseLong = doc.getLong("fase");
                        int fase = (faseLong != null) ? faseLong.intValue() : 1;

                        // Lee el nombre de la bicicleta (opcional)
                        String bicicleta = doc.getString("bicicleta");
                        if (tvBicicleta != null && bicicleta != null) {
                            tvBicicleta.setText(bicicleta);
                        }

                        actualizarBarra(fase);
                    } else {
                        tvEstadoActual.setText("No tienes bicicletas en el taller actualmente.");
                        barraEstadoBicicleta.setProgress(0);
                    }
                });
    }

    private void actualizarBarra(int fase) {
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
}