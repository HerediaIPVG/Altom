package cl.ipvg.proyectoaltom;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;
import java.util.Locale;

public class ProductoAdapter extends RecyclerView.Adapter<ProductoAdapter.ProductoViewHolder> {

    private final List<Producto> lista;
    private final Runnable onCartUpdated;

    public ProductoAdapter(List<Producto> lista, Runnable onCartUpdated) {
        this.lista = lista;
        this.onCartUpdated = onCartUpdated;
    }

    @NonNull
    @Override
    public ProductoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.items_producto, parent, false);
        return new ProductoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductoViewHolder holder, int position) {
        Producto prod = lista.get(position);
        if (prod == null) return;

        if (holder.ivProducto != null) {
            String nombre = prod.getNombre() != null ? prod.getNombre().toLowerCase() : "";

            if (nombre.contains("suspensión") || nombre.contains("suspension") || nombre.contains("suspens")) {
                holder.ivProducto.setImageResource(R.drawable.suspencion);
            } else if (nombre.contains("freno")) {
                holder.ivProducto.setImageResource(R.drawable.frenos);
            } else if (nombre.contains("general")) {
                holder.ivProducto.setImageResource(R.drawable.mantencion_general);
            } else {
                holder.ivProducto.setImageResource(R.drawable.mantencion);
            }
        }

        if (holder.tvNombre != null) {
            holder.tvNombre.setText(prod.getNombre() != null ? prod.getNombre() : "Servicio ALTOM");
        }
        if (holder.tvPrecio != null) {
            holder.tvPrecio.setText(String.format(Locale.US, "$%.0f", prod.getPrecio()));
        }

        if (holder.tvCategoria != null) {
            if (prod.getCategoria() != null && !prod.getCategoria().trim().isEmpty()) {
                holder.tvCategoria.setText(prod.getCategoria());
                holder.tvCategoria.setVisibility(View.VISIBLE);
            } else {
                holder.tvCategoria.setVisibility(View.GONE);
            }
        }

        if (holder.tvStock != null) {
            if (prod.getStock() > 0) {
                holder.tvStock.setText("Stock: " + prod.getStock());
                holder.tvStock.setVisibility(View.VISIBLE);
            } else {
                holder.tvStock.setVisibility(View.GONE);
            }
        }

        if (holder.tvDescripcion != null) {
            if (prod.getDescripcion() != null && !prod.getDescripcion().trim().isEmpty()) {
                holder.tvDescripcion.setText(prod.getDescripcion());
                holder.tvDescripcion.setVisibility(View.VISIBLE);
            } else {
                holder.tvDescripcion.setVisibility(View.GONE);
            }
        }

        if (holder.btnAgregarCarro != null) {
            holder.btnAgregarCarro.setOnClickListener(v -> {
                Context context = v.getContext();
                CarritoManager.getInstance().agregarProducto(prod);
                Toast.makeText(context, "Agregado al carrito: " + prod.getNombre(), Toast.LENGTH_SHORT).show();

                if (onCartUpdated != null) {
                    onCartUpdated.run();
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return lista != null ? lista.size() : 0;
    }

    public static class ProductoViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvCategoria, tvDescripcion, tvPrecio, tvStock;
        Button btnAgregarCarro;
        ImageView ivProducto;

        public ProductoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombreProducto);
            tvCategoria = itemView.findViewById(R.id.tvCategoriaProducto);
            tvDescripcion = itemView.findViewById(R.id.tvDescripcionProducto);
            tvPrecio = itemView.findViewById(R.id.tvPrecioProducto);
            tvStock = itemView.findViewById(R.id.tvStockProducto);
            btnAgregarCarro = itemView.findViewById(R.id.btnAgregarCarro);
            ivProducto = itemView.findViewById(R.id.ivProducto);
        }
    }
}