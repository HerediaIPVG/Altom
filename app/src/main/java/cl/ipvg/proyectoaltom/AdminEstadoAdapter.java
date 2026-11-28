package cl.ipvg.proyectoaltom;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adaptador para mostrar en el Panel de Administrador cada bicicleta activa en taller,
 * agrupada por usuario (nombre, correo, servicio contratado, orden y fase actual) junto
 * con controles para cambiar de fase o marcarla como Entregada.
 */
public class AdminEstadoAdapter extends RecyclerView.Adapter<AdminEstadoAdapter.EstadoViewHolder> {

    /** Interfaz de eventos para actualizar estado o marcar como entregada. */
    public interface OnEstadoAdminListener {
        void onCambiarEstadoClick(DocumentSnapshot doc);
        void onMarcarEntregadaClick(DocumentSnapshot doc);
    }

    private final List<DocumentSnapshot> listaEstados;
    private final OnEstadoAdminListener listener;

    /**
     * Construye el adaptador de seguimiento de bicicletas para el administrador.
     *
     * @param listaEstados Lista de documentos activos de la colección {@code estado}.
     * @param listener     Manejador de clics sobre los botones de acción.
     */
    public AdminEstadoAdapter(List<DocumentSnapshot> listaEstados, OnEstadoAdminListener listener) {
        this.listaEstados = listaEstados;
        this.listener = listener;
    }

    @NonNull
    @Override
    public EstadoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_estado, parent, false);
        return new EstadoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EstadoViewHolder holder, int position) {
        DocumentSnapshot doc = listaEstados.get(position);
        if (doc == null) return;

        String clienteNombre = doc.getString("clienteNombre") != null ? doc.getString("clienteNombre") : "Cliente ALTOM";
        String clienteCorreo = doc.getString("clienteCorreo") != null ? doc.getString("clienteCorreo") : "";
        String bicicleta = doc.getString("bicicleta") != null ? doc.getString("bicicleta") : "Servicio de Taller";
        String orden = doc.getString("ordenCompra");
        Long faseLong = doc.getLong("fase");
        int fase = (faseLong != null) ? faseLong.intValue() : 1;

        holder.tvClienteNombre.setText(clienteNombre);
        holder.tvClienteCorreo.setText(clienteCorreo);
        holder.tvServicioBici.setText(bicicleta);

        Timestamp fechaIngreso = doc.getTimestamp("fechaIngreso");
        String fechaTexto = (fechaIngreso != null)
                ? new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(fechaIngreso.toDate().getTime()))
                : "Reciente";

        holder.tvOrdenFecha.setText((orden != null ? "Orden: " + orden + "  •  " : "") + "Ingreso: " + fechaTexto);

        // Etiqueta y color según la fase actual (1 a 4)
        switch (fase) {
            case 1:
                holder.tvFaseActual.setText("Fase 1/4: En espera (25%)");
                holder.tvFaseActual.setTextColor(Color.parseColor("#E67E22"));
                break;
            case 2:
                holder.tvFaseActual.setText("Fase 2/4: En proceso (50%)");
                holder.tvFaseActual.setTextColor(Color.parseColor("#2980B9"));
                break;
            case 3:
                holder.tvFaseActual.setText("Fase 3/4: Fase final (75%)");
                holder.tvFaseActual.setTextColor(Color.parseColor("#8E44AD"));
                break;
            case 4:
                holder.tvFaseActual.setText("Fase 4/4: Terminada - Lista para retiro (100%)");
                holder.tvFaseActual.setTextColor(Color.parseColor("#27AE60"));
                break;
            default:
                holder.tvFaseActual.setText("Fase 1/4: En espera");
                holder.tvFaseActual.setTextColor(Color.parseColor("#E67E22"));
                break;
        }

        holder.btnCambiarEstado.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCambiarEstadoClick(doc);
            }
        });

        holder.btnMarcarEntregada.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMarcarEntregadaClick(doc);
            }
        });
    }

    @Override
    public int getItemCount() {
        return listaEstados != null ? listaEstados.size() : 0;
    }

    /**
     * ViewHolder que mantiene las referencias de la tarjeta {@code item_admin_estado.xml}.
     */
    public static class EstadoViewHolder extends RecyclerView.ViewHolder {
        TextView tvClienteNombre, tvClienteCorreo, tvServicioBici, tvOrdenFecha, tvFaseActual;
        Button btnCambiarEstado, btnMarcarEntregada;

        public EstadoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvClienteNombre = itemView.findViewById(R.id.tvEstadoClienteNombre);
            tvClienteCorreo = itemView.findViewById(R.id.tvEstadoClienteCorreo);
            tvServicioBici = itemView.findViewById(R.id.tvEstadoServicioBici);
            tvOrdenFecha = itemView.findViewById(R.id.tvEstadoOrdenFecha);
            tvFaseActual = itemView.findViewById(R.id.tvEstadoFaseActual);
            btnCambiarEstado = itemView.findViewById(R.id.btnAdminCambiarEstado);
            btnMarcarEntregada = itemView.findViewById(R.id.btnAdminMarcarEntregada);
        }
    }
}