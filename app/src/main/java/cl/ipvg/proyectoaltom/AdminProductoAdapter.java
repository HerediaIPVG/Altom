package cl.ipvg.proyectoaltom;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;
import java.util.Locale;

public class AdminProductoAdapter extends RecyclerView.Adapter<AdminProductoAdapter.AdminViewHolder> {

    private final List<Producto> lista;
    private final OnProductoEditListener listener;

    public interface OnProductoEditListener {
        void onEditClick(Producto producto);
    }

    public AdminProductoAdapter(List<Producto> lista, OnProductoEditListener listener) {
        this.lista = lista;
        this.listener = listener;
    }

    @NonNull
    @Override
    public AdminViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_producto, parent, false);
        return new AdminViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AdminViewHolder holder, int position) {
        Producto prod = lista.get(position);
        if (prod == null) return;

        holder.tvNombre.setText(prod.getNombre());
        holder.tvPrecio.setText(String.format(Locale.US, "$%.0f", prod.getPrecio()));
        String estadoTexto = prod.isActivo() ? "Activo" : "Pausado";
        holder.tvStock.setText("Stock: " + prod.getStock() + " • " + estadoTexto);

        cargarImagenEnVista(holder.ivProducto, prod);

        holder.btnEditar.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditClick(prod);
            }
        });
    }

    private void cargarImagenEnVista(ImageView imageView, Producto prod) {
        if (imageView == null) return;
        String imgRef = prod.getImagenUrl() != null ? prod.getImagenUrl().trim() : "";

        if (imgRef.startsWith("data:image")) {
            try {
                String pureBase64 = imgRef.substring(imgRef.indexOf(",") + 1);
                byte[] decodedBytes = Base64.decode(pureBase64, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                if (bmp != null) {
                    imageView.setImageBitmap(bmp);
                    return;
                }
            } catch (Exception ignored) { }
            imageView.setImageResource(R.drawable.mantencion);
        } else if (imgRef.startsWith("http://") || imgRef.startsWith("https://")) {
            Glide.with(imageView.getContext())
                    .load(imgRef)
                    .centerCrop()
                    .placeholder(R.drawable.mantencion)
                    .into(imageView);
        } else if (imgRef.equals("suspencion")) {
            imageView.setImageResource(R.drawable.suspencion);
        } else if (imgRef.equals("frenos")) {
            imageView.setImageResource(R.drawable.frenos);
        } else if (imgRef.equals("mantencion_general")) {
            imageView.setImageResource(R.drawable.mantencion_general);
        } else if (imgRef.equals("mantencion")) {
            imageView.setImageResource(R.drawable.mantencion);
        } else {
            String nombre = prod.getNombre() != null ? prod.getNombre().toLowerCase() : "";
            if (nombre.contains("suspensión") || nombre.contains("suspension") || nombre.contains("suspens")) {
                imageView.setImageResource(R.drawable.suspencion);
            } else if (nombre.contains("freno")) {
                imageView.setImageResource(R.drawable.frenos);
            } else if (nombre.contains("general")) {
                imageView.setImageResource(R.drawable.mantencion_general);
            } else {
                imageView.setImageResource(R.drawable.mantencion);
            }
        }
    }

    @Override
    public int getItemCount() {
        return lista != null ? lista.size() : 0;
    }

    public static class AdminViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvPrecio, tvStock;
        Button btnEditar;
        ImageView ivProducto;

        public AdminViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvAdminNombre);
            tvPrecio = itemView.findViewById(R.id.tvAdminPrecio);
            tvStock = itemView.findViewById(R.id.tvAdminStock);
            btnEditar = itemView.findViewById(R.id.btnEditarProducto);
            ivProducto = itemView.findViewById(R.id.ivAdminProducto);
        }
    }
}