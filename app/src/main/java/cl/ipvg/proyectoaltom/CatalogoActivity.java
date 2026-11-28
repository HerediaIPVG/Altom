package cl.ipvg.proyectoaltom;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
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

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Actividad principal del catálogo de servicios y repuestos del Taller ALTOM.
 */
public class CatalogoActivity extends AppCompatActivity {

    public static final String WHATSAPP_NUMERO_TELEFONO = "+56 9 3681 6663";
    public static final String WHATSAPP_MENSAJE_DEFAULT =
            "Hola tienes alguna consulta o pedido para tu bicicleta en el cual te podamos ayudar.";

    public static final String TALLER_MAPS_URL = "https://maps.app.goo.gl/qhuYshQXtsDomNM6A";
    public static final String TALLER_NOMBRE = "Altom mechanics";

    private RecyclerView rvProductos;
    private ProductoAdapter adapter;
    private List<Producto> listaProductos;
    private FirebaseFirestore db;
    private ListenerRegistration serviciosListener;

    private Button btnComprar;
    private Button btnWhatsApp;
    private Button btnMaps;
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
        btnWhatsApp = findViewById(R.id.btnWhatsApp);
        btnMaps = findViewById(R.id.btnMaps);
        ivIconoPerfil = findViewById(R.id.ivIconoPerfil);
        ivIconoCarrito = findViewById(R.id.imageView3);
        tvBadgeCarrito = findViewById(R.id.tvBadgeCarrito);

        if (!esInvitado && user != null && user.getPhotoUrl() != null && ivIconoPerfil != null) {
            ivIconoPerfil.setImageTintList(null);
            Glide.with(this)
                    .load(user.getPhotoUrl())
                    .circleCrop()
                    .into(ivIconoPerfil);
        }

        if (ivIconoPerfil != null) {
            ivIconoPerfil.setOnClickListener(v ->
                    startActivity(new Intent(CatalogoActivity.this, PerfilActivity.class))
            );
        }

        if (ivIconoCarrito != null) {
            ivIconoCarrito.setOnClickListener(v -> {
                if (esInvitado) {
                    Toast.makeText(CatalogoActivity.this,
                            "Inicia sesión para usar el carrito de compras",
                            Toast.LENGTH_SHORT).show();
                } else {
                    abrirPantallaCarrito();
                }
            });
        }

        rvProductos.setLayoutManager(new LinearLayoutManager(this));
        listaProductos = new ArrayList<>();
        adapter = new ProductoAdapter(listaProductos, this::actualizarTotalBoton, esInvitado);
        rvProductos.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        escucharServiciosEnTiempoReal();

        if (btnComprar != null) {
            actualizarTotalBoton();
            btnComprar.setOnClickListener(v -> {
                if (esInvitado) {
                    Toast.makeText(CatalogoActivity.this,
                            "Inicia sesión para realizar compras",
                            Toast.LENGTH_SHORT).show();
                } else {
                    abrirPantallaCarrito();
                }
            });
        }

        if (btnWhatsApp != null) {
            btnWhatsApp.setOnClickListener(v -> contactarPorWhatsApp());
        }

        if (btnMaps != null) {
            btnMaps.setOnClickListener(v -> abrirUbicacionTaller());
        }
    }

    private void contactarPorWhatsApp() {
        String numeroLimpio = WHATSAPP_NUMERO_TELEFONO.replaceAll("[^0-9]", "");
        String urlWhatsApp;
        try {
            String mensajeEncoded = URLEncoder.encode(WHATSAPP_MENSAJE_DEFAULT, StandardCharsets.UTF_8.name());
            urlWhatsApp = "https://wa.me/" + numeroLimpio + "?text=" + mensajeEncoded;
        } catch (Exception e) {
            urlWhatsApp = "https://wa.me/" + numeroLimpio + "?text=" + Uri.encode(WHATSAPP_MENSAJE_DEFAULT);
        }

        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(urlWhatsApp));
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "WhatsApp no está disponible en este dispositivo", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo abrir WhatsApp: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void abrirUbicacionTaller() {
        Uri uriTienda = Uri.parse(TALLER_MAPS_URL);
        try {
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, uriTienda);
            mapIntent.setPackage("com.google.android.apps.maps");
            startActivity(mapIntent);
        } catch (ActivityNotFoundException e) {
            try {
                Intent webIntent = new Intent(Intent.ACTION_VIEW, uriTienda);
                startActivity(webIntent);
            } catch (Exception ex) {
                Toast.makeText(this,
                        "No se encontró Google Maps ni un navegador web disponible",
                        Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this,
                    "Error al abrir la ubicación del taller: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void abrirPantallaCarrito() {
        startActivity(new Intent(CatalogoActivity.this, Carrito.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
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

        if (tvBadgeCarrito != null) {
            if (cantidadItems > 0) {
                tvBadgeCarrito.setText(String.valueOf(cantidadItems));
                tvBadgeCarrito.setVisibility(View.VISIBLE);
            } else {
                tvBadgeCarrito.setVisibility(View.GONE);
            }
        }

        if (btnComprar != null) {
            if (total > 0) {
                btnComprar.setText(String.format(Locale.US, "Ver Carrito  •  $%.0f", total));
            } else {
                btnComprar.setText("Ver Carrito");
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
        listaProductos.add(new Producto("Mantención General", "Taller Completo", 45000, 5, "Revisión integral de la bicicleta"));
        listaProductos.add(new Producto("200hrs Suspensión", "Mantención", 30000, 10, "Ajuste y lubricación"));
        listaProductos.add(new Producto("Mantención de Frenos", "Seguridad", 15000, 15, "Regulación y cambio de pastillas"));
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