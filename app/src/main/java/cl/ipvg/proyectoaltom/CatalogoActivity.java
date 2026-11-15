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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CatalogoActivity extends AppCompatActivity {

    // ==========================================================
    // CONSTANTES DE CONTACTO WHATSAPP (FÁCILMENTE EDITABLES)
    // ==========================================================
    // Número telefónico en formato internacional (sin '+' ni espacios).
    // Ejemplo para Chile (+56 9): "56912345678"
    public static final String WHATSAPP_NUMERO_TELEFONO = "56912345678";

    // Mensaje predeterminado para agendar o coordinar la reparación de una bicicleta
    public static final String WHATSAPP_MENSAJE_DEFAULT = "Hola Taller ALTOM, me gustaría coordinar y agendar la reparación de mi bicicleta.";

    // ==========================================================
    // CONSTANTES DE UBICACIÓN DEL TALLER (FÁCILMENTE EDITABLES)
    // ==========================================================
    // Coordenadas geográficas del taller de reparaciones (Latitud y Longitud)
    // Coordenadas de ejemplo: Concepción, Chile (cercano a Instituto Profesional Virginio Gómez)
    public static final String TALLER_LATITUD = "-36.8261";
    public static final String TALLER_LONGITUD = "-73.0503";

    // Nombre identificador del local/taller para la búsqueda en mapas
    public static final String TALLER_NOMBRE = "Taller de Bicicletas ALTOM";

    private RecyclerView rvProductos;
    private ProductoAdapter adapter;
    private List<Producto> listaProductos;
    private FirebaseFirestore db;
    private Button btnComprar;
    private Button btnWhatsApp;
    private Button btnMaps;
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
        btnWhatsApp = findViewById(R.id.btnWhatsApp);
        btnMaps = findViewById(R.id.btnMaps);
        ivIconoPerfil = findViewById(R.id.ivIconoPerfil);
        ivIconoCarrito = findViewById(R.id.imageView3);
        tvBadgeCarrito = findViewById(R.id.tvBadgeCarrito);

        // Clic en Perfil
        if (ivIconoPerfil != null) {
            ivIconoPerfil.setOnClickListener(v -> {
                startActivity(new Intent(CatalogoActivity.this, PerfilActivity.class));
            });
        }

        // Clic en Carrito superior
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

        // 5. Botón de Contacto por WhatsApp para agendar reparación
        if (btnWhatsApp != null) {
            btnWhatsApp.setOnClickListener(v -> contactarPorWhatsApp());
        }

        // 6. Botón para ver la ubicación del taller en Google Maps
        if (btnMaps != null) {
            btnMaps.setOnClickListener(v -> abrirUbicacionTaller());
        }
    }

    /**
     * Lanza un Intent con ACTION_VIEW hacia WhatsApp usando el esquema https://wa.me/
     * para agendar o coordinar la reparación de una bicicleta.
     * Codifica el mensaje de forma segura y maneja la ausencia de WhatsApp en el dispositivo.
     */
    private void contactarPorWhatsApp() {
        // Codificar el mensaje de forma segura capturando UnsupportedEncodingException
        String urlWhatsApp;
        try {
            String mensajeEncoded = URLEncoder.encode(WHATSAPP_MENSAJE_DEFAULT, StandardCharsets.UTF_8.name());
            urlWhatsApp = "https://wa.me/" + WHATSAPP_NUMERO_TELEFONO + "?text=" + mensajeEncoded;
        } catch (Exception e) {
            // Respaldo de codificación con Uri.encode de Android (no lanza checked exceptions)
            urlWhatsApp = "https://wa.me/" + WHATSAPP_NUMERO_TELEFONO + "?text=" + Uri.encode(WHATSAPP_MENSAJE_DEFAULT);
        }

        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(urlWhatsApp));
            intent.setPackage("com.whatsapp"); // Prioriza la app oficial de WhatsApp

            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            // Manejo de error: Intento alternativo con WhatsApp Business o notificación al usuario
            try {
                Intent intentBusiness = new Intent(Intent.ACTION_VIEW, Uri.parse(urlWhatsApp));
                intentBusiness.setPackage("com.whatsapp.w4b");
                startActivity(intentBusiness);
            } catch (ActivityNotFoundException ex) {
                Toast.makeText(this, "WhatsApp no está instalado en este dispositivo", Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error al abrir WhatsApp: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Abre Google Maps apuntando a las coordenadas y nombre del local del taller de reparaciones.
     * Si la aplicación oficial de Google Maps no está instalada, captura ActivityNotFoundException
     * y utiliza como respaldo el navegador web con la URL directa de Google Maps.
     */
    private void abrirUbicacionTaller() {
        try {
            // Intent con esquema geo apuntando a las coordenadas y búsqueda del taller
            String uriGeo = "geo:" + TALLER_LATITUD + "," + TALLER_LONGITUD + "?q=" + Uri.encode(TALLER_LATITUD + "," + TALLER_LONGITUD + "(" + TALLER_NOMBRE + ")");
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uriGeo));
            mapIntent.setPackage("com.google.android.apps.maps");

            startActivity(mapIntent);
        } catch (ActivityNotFoundException e) {
            // Respaldo en navegador web en caso de no contar con Google Maps instalado
            try {
                String urlWebMaps = "https://www.google.com/maps/search/?api=1&query=" + TALLER_LATITUD + "," + TALLER_LONGITUD;
                Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(urlWebMaps));
                startActivity(webIntent);
            } catch (Exception ex) {
                Toast.makeText(this, "No se encontró una aplicación de mapas ni navegador web disponible", Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error al abrir la ubicación del taller: " + e.getMessage(), Toast.LENGTH_SHORT).show();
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
