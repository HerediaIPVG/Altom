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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CatalogoActivity extends AppCompatActivity {

    private RecyclerView rvProductos;
    private ProductoAdapter adapter;
    private List<Producto> listaProductos;
    private FirebaseFirestore db;
    private Button btnComprar;
    private ImageView ivIconoPerfil;
    private ImageView ivIconoCarrito;
    private TextView tvBadgeCarrito;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_catalogo1);

        // 1. Enlazar vistas
        rvProductos = findViewById(R.id.rvProductos);
        btnComprar = findViewById(R.id.btnComprar);
        ivIconoPerfil = findViewById(R.id.ivIconoPerfil);
        ivIconoCarrito = findViewById(R.id.imageView3);
        tvBadgeCarrito = findViewById(R.id.tvBadgeCarrito);

        // Clic en Perfil
        if (ivIconoPerfil != null) {
            ivIconoPerfil.setOnClickListener(v -> {
                startActivity(new Intent(CatalogoActivity.this, PerfilActivity.class));
            });
        }

        // Clic en Carrito superior (Abre la pantalla Carrito.java con el nuevo layout)
        if (ivIconoCarrito != null) {
            ivIconoCarrito.setOnClickListener(v -> abrirPantallaCarrito());
        }

        // 2. Configurar RecyclerView
        rvProductos.setLayoutManager(new LinearLayoutManager(this));
        listaProductos = new ArrayList<>();

        adapter = new ProductoAdapter(listaProductos, this::actualizarTotalBoton);
        rvProductos.setAdapter(adapter);

        // 3. Inicializar Firestore y cargar colección
        db = FirebaseFirestore.getInstance();
        cargarServiciosDesdeFirestore();

        // 4. Botón inferior para abrir el Carrito de Compras
        if (btnComprar != null) {
            actualizarTotalBoton();
            btnComprar.setOnClickListener(v -> abrirPantallaCarrito());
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

    private void actualizarTotalBoton() {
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

    private void cargarServiciosDesdeFirestore() {
        db.collection("servicios")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    listaProductos.clear();
                    if (!queryDocumentSnapshots.isEmpty()) {
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            Producto prod = mapearDocumentoAProducto(doc);
                            if (prod != null) {
                                listaProductos.add(prod);
                            }
                        }
                        adapter.notifyDataSetChanged();
                    } else {
                        cargarServiciosFallback();
                        Toast.makeText(this, "Mostrando catálogo de servicios ALTOM", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    cargarServiciosFallback();
                    Toast.makeText(this, "Modo sin conexión: cargando catálogo local ALTOM", Toast.LENGTH_SHORT).show();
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
        try {
            Producto prod = doc.toObject(Producto.class);
            if (prod != null) {
                prod.setId(doc.getId());
                return prod;
            }
        } catch (Exception ignored) {
            // Respaldo manual en caso de diferencias de tipos en Firestore
        }

        Producto prod = new Producto();
        prod.setId(doc.getId());
        prod.setNombre(doc.getString("nombre") != null ? doc.getString("nombre") : "Servicio ALTOM");
        prod.setCategoria(doc.getString("categoria"));
        prod.setDescripcion(doc.getString("descripcion"));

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
        return prod;
    }
}