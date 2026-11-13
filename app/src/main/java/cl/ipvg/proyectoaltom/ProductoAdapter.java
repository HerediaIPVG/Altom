package cl.ipvg.proyectoaltom;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class ProductoAdapter extends RecyclerView.Adapter<ProductoAdapter.ProductoViewHolder> {

    private final List<Producto> lista;
    private final Runnable onCartUpdated;
    private final boolean esInvitado;

    public ProductoAdapter(List<Producto> lista, Runnable onCartUpdated, boolean esInvitado) {
        this.lista = lista;
        this.onCartUpdated = onCartUpdated;
        this.esInvitado = esInvitado;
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

        if (holder.tvNombre != null) holder.tvNombre.setText(prod.getNombre());
        if (holder.tvPrecio != null) holder.tvPrecio.setText(String.format(Locale.US, "$%.0f", prod.getPrecio()));

        if (holder.btnAgregarCarro != null) {
            // DISEÑO NORMAL PARA TODOS
            holder.btnAgregarCarro.setText("+ Carro");
            holder.btnAgregarCarro.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#F35600")));

            // ACCIONES DIFERENTES
            if (esInvitado) {
                holder.btnAgregarCarro.setOnClickListener(v -> {
                    Toast.makeText(v.getContext(), "Inicia sesión para agregar al carrito", Toast.LENGTH_SHORT).show();
                });
            } else {
                holder.btnAgregarCarro.setOnClickListener(v -> {
                    Context context = v.getContext();
                    CarritoManager.getInstance().agregarProducto(prod);
                    Toast.makeText(context, "Agregado: " + prod.getNombre(), Toast.LENGTH_SHORT).show();

                    if (onCartUpdated != null) {
                        onCartUpdated.run();
                    }
                });
            }
        }
    }

    @Override
    public int getItemCount() {
        return lista != null ? lista.size() : 0;
    }

    public static class ProductoViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvPrecio;
        Button btnAgregarCarro;

        public ProductoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombreProducto);
            tvPrecio = itemView.findViewById(R.id.tvPrecioProducto);
            btnAgregarCarro = itemView.findViewById(R.id.btnAgregarCarro);
        }
    }
}