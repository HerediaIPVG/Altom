package cl.ipvg.proyectoaltom;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;
import java.util.Locale;

public class ProductoAdapter extends RecyclerView.Adapter<ProductoAdapter.ProductoViewHolder> {

    private final List<Producto> lista;
    private final Runnable onCartUpdated;
    private final boolean esInvitado;

    public ProductoAdapter(List<Producto> lista, Runnable onCartUpdated) {
        this(lista, onCartUpdated, false);
    }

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

        // 1. Asignación de imagen (Galería Base64, URL o ícono del taller)
        if (holder.ivProducto != null) {
            String imgRef = prod.getImagenUrl() != null ? prod.getImagenUrl().trim() : "";

            if (imgRef.startsWith("data:image")) {
                try {
                    String pureBase64 = imgRef.substring(imgRef.indexOf(",") + 1);
                    byte[] decodedBytes = Base64.decode(pureBase64, Base64.DEFAULT);
                    Bitmap bmp = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                    if (bmp != null) {
                        holder.ivProducto.setImageBitmap(bmp);
                    } else {
                        holder.ivProducto.setImageResource(R.drawable.mantencion);
                    }
                } catch (Exception e) {
                    holder.ivProducto.setImageResource(R.drawable.mantencion);
                }
            } else if (imgRef.startsWith("http://") || imgRef.startsWith("https://")) {
                Glide.with(holder.itemView.getContext())
                        .load(imgRef)
                        .centerCrop()
                        .placeholder(R.drawable.mantencion)
                        .into(holder.ivProducto);
            } else if (imgRef.equals("suspencion")) {
                holder.ivProducto.setImageResource(R.drawable.suspencion);
            } else if (imgRef.equals("frenos")) {
                holder.ivProducto.setImageResource(R.drawable.frenos);
            } else if (imgRef.equals("mantencion_general")) {
                holder.ivProducto.setImageResource(R.drawable.mantencion_general);
            } else if (imgRef.equals("mantencion")) {
                holder.ivProducto.setImageResource(R.drawable.mantencion);
            } else {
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
        }

        // 2. Nombre y Precio
        if (holder.tvNombre != null) {
            holder.tvNombre.setText(prod.getNombre() != null ? prod.getNombre() : "Servicio ALTOM");
        }
        if (holder.tvPrecio != null) {
            holder.tvPrecio.setText(String.format(Locale.US, "$%.0f", prod.getPrecio()));
        }

        // 3. Categoría
        if (holder.tvCategoria != null) {
            if (prod.getCategoria() != null && !prod.getCategoria().trim().isEmpty()) {
                holder.tvCategoria.setText(prod.getCategoria());
                holder.tvCategoria.setVisibility(View.VISIBLE);
            } else {
                holder.tvCategoria.setText("Taller ALTOM");
                holder.tvCategoria.setVisibility(View.VISIBLE);
            }
        }

        // 4. Stock
        if (holder.tvStock != null) {
            if (prod.getStock() > 0) {
                holder.tvStock.setText("Disponibles: " + prod.getStock());
                holder.tvStock.setVisibility(View.VISIBLE);
            } else {
                holder.tvStock.setText("Bajo reserva");
                holder.tvStock.setVisibility(View.VISIBLE);
            }
        }

        // 5. Descripción
        if (holder.tvDescripcion != null) {
            if (prod.getDescripcion() != null && !prod.getDescripcion().trim().isEmpty()) {
                holder.tvDescripcion.setText(prod.getDescripcion());
                holder.tvDescripcion.setVisibility(View.VISIBLE);
            } else {
                holder.tvDescripcion.setVisibility(View.GONE);
            }
        }

        // 6. Botón Agregar al Carrito
        if (holder.btnAgregarCarro != null) {
            holder.btnAgregarCarro.setText("+ Carro");
            holder.btnAgregarCarro.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#F35600")));

            if (esInvitado) {
                holder.btnAgregarCarro.setOnClickListener(v ->
                        Toast.makeText(v.getContext(), "Inicia sesión para agregar al carrito", Toast.LENGTH_SHORT).show()
                );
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
