package cl.ipvg.proyectoaltom;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CatalogoActivity extends AppCompatActivity {

    private RecyclerView rvProductos;
    private ProductoAdapter adapter;
    private List<Producto> listaProductos;
    private FirebaseFirestore db;
    private ListenerRegistration serviciosListener;
    private Button btnComprar;
    private ImageView ivIconoPerfil;
    private ImageView ivIconoCarrito;
    private TextView tvBadgeCarrito;

    private boolean esInvitado = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_catalogo1);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.isAnonymous() || getIntent().getBooleanExtra("ES_INVITADO", false)) {
            esInvitado = true;
        }

        rvProductos = findViewById(R.id.rvProductos);
        btnComprar = findViewById(R.id.btnComprar);
        ivIconoPerfil = findViewById(R.id.ivIconoPerfil);
        ivIconoCarrito = findViewById(R.id.imageView3);
        tvBadgeCarrito = findViewById(R.id.tvBadgeCarrito);

        // Si inició sesión con Google, mostramos su foto real en el encabezado
        if (!esInvitado && user != null && user.getPhotoUrl() != null && ivIconoPerfil != null) {
            ivIconoPerfil.setImageTintList(null);
            Glide.with(this)
                    .load(user.getPhotoUrl())
                    .circleCrop()
                    .into(ivIconoPerfil);
        }

        // Perfil accesible para ambos (en PerfilActivity el invitado ve la opción de Iniciar Sesión)
        if (ivIconoPerfil != null) {
            ivIconoPerfil.setOnClickListener(v ->
                    startActivity(new Intent(CatalogoActivity.this, PerfilActivity.class))
            );
        }

        // Icono superior del carrito bloqueado para invitados
        if (ivIconoCarrito != null) {
            ivIconoCarrito.setOnClickListener(v -> {
                if (esInvitado) {
                    Toast.makeText(CatalogoActivity.this, "Inicia sesión para usar el carrito", Toast.LENGTH_SHORT).show();
                } else {
                    abrirPantallaCarrito();
                }
            });
        }

        rvProductos.setLayoutManager(new LinearLayoutManager(this));
        listaProductos = new ArrayList<>();

        // El adaptador muestra fotos y precios actualizados a todos, pero bloquea "+ Carro" si esInvitado = true
        adapter = new ProductoAdapter(listaProductos, this::actualizarTotalBoton, esInvitado);
        rvProductos.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        escucharServiciosEnTiempoReal();

        // Botón inferior bloqueado para invitados
        if (btnComprar != null) {
            actualizarTotalBoton();
            btnComprar.setOnClickListener(v -> {
                if (esInvitado) {
                    Toast.makeText(CatalogoActivity.this, "Inicia sesión para realizar compras", Toast.LENGTH_SHORT).show();
                } else {
                    abrirPantallaCarrito();
                }
            });
        }
    }

    private void abrirPantallaCarrito() {
        Intent intent = new Intent(CatalogoActivity.this, Carrito.class);
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarTotalBoton();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (serviciosListener != null) {
            serviciosListener.remove();
        }
    }

    private void actualizarTotalBoton() {
        if (esInvitado) {
            if (btnComprar != null) btnComprar.setText("Ver Carrito");
            if (tvBadgeCarrito != null) tvBadgeCarrito.setVisibility(View.GONE);
            return;
        }

        double total = CarritoManager.getInstance().obtenerTotal();
        int cantidadItems = CarritoManager.getInstance().obtenerCantidadTotalItems();

        if (btnComprar != null) {
            if (cantidadItems > 0) {
                btnComprar.setText(String.format(Locale.US, "Ver Carrito (%d) • $%.0f", cantidadItems, total));
            } else {
                btnComprar.setText("Ver Carrito");
            }
        }

        if (tvBadgeCarrito != null) {
            if (cantidadItems > 0) {
                tvBadgeCarrito.setVisibility(View.VISIBLE);
                tvBadgeCarrito.setText(String.valueOf(cantidadItems));
            } else {
                tvBadgeCarrito.setVisibility(View.GONE);
            }
        }
    }

    private void escucharServiciosEnTiempoReal() {
        serviciosListener = db.collection("servicios")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        cargarServiciosFallback();
                        return;
                    }

                    if (snapshots != null && !snapshots.isEmpty()) {
                        listaProductos.clear();
                        for (DocumentSnapshot doc : snapshots) {
                            Producto prod = mapearDocumentoAProducto(doc);
                            if (prod != null && prod.isActivo()) {
                                listaProductos.add(prod);
                            }
                        }
                        adapter.notifyDataSetChanged();
                    } else {
                        cargarServiciosFallback();
                    }
                });
    }

    private void cargarServiciosFallback() {
        listaProductos.clear();
        listaProductos.add(new Producto("Mantención General Bicicleta", "Taller Bicicletas", 25000, 15, "Revisión integral, desarme, limpieza profunda, lubricación de rodamientos y ajuste de cambios y frenos."));
        listaProductos.add(new Producto("Regulación y Purga de Frenos", "Frenos Hidráulicos / Disco", 15000, 20, "Alineación de cálipers, cambio y purga de líquido de frenos mineral/DOT y reemplazo de pastillas."));
        listaProductos.add(new Producto("Mantención de Suspensión Delantera", "Horquillas y Amortiguadores", 30000, 8, "Limpieza de barras, cambio de retenes, guardapolvos y fluido hidráulico para horquillas RockShox / Fox / Suntour."));
        listaProductos.add(new Producto("Centrado y Tensado de Ruedas", "Ruedas y Neumáticos", 12000, 12, "Calibración y alineación milimétrica de rayos para llantas de aluminio y carbono con tensiómetro."));
        listaProductos.add(new Producto("Ajuste de Transmisión Completa", "Transmisión y Cambios", 10000, 25, "Sincronización de piñones, pata de cambio Shimano / SRAM y regulación de cables y fundas."));
        adapter.notifyDataSetChanged();
    }

    private Producto mapearDocumentoAProducto(DocumentSnapshot doc) {
        Producto prod = new Producto();
        prod.setId(doc.getId());
        prod.setNombre(doc.getString("nombre") != null ? doc.getString("nombre") : "Servicio ALTOM");
        prod.setCategoria(doc.getString("categoria"));
        prod.setDescripcion(doc.getString("descripcion"));
        prod.setImagenUrl(doc.getString("imagenUrl") != null ? doc.getString("imagenUrl") : "");

        Object precioObj = doc.get("precio");
        if (precioObj instanceof Number) {
            prod.setPrecio(((Number) precioObj).doubleValue());
        } else if (precioObj instanceof String) {
            try {
                prod.setPrecio(Double.parseDouble(((String) precioObj).replaceAll("[^0-9.]", "")));
            } catch (NumberFormatException ignored) {
                prod.setPrecio(0);
            }
        }

        Object stockObj = doc.get("stock");
        if (stockObj instanceof Number) {
            prod.setStock(((Number) stockObj).intValue());
        }

        Boolean activoObj = doc.getBoolean("activo");
        prod.setActivo(activoObj != null ? activoObj : true);

        return prod;
    }
}