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

    // VARIABLE PARA CONTROLAR EL MODO INVITADO
    private boolean esInvitado = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_catalogo1);

        // VERIFICAMOS SI ENTRO POR EL MODO DEMO
        esInvitado = getIntent().getBooleanExtra("ES_INVITADO", false);

        // 1. Enlazar vistas
        rvProductos = findViewById(R.id.rvProductos);
        btnComprar = findViewById(R.id.btnComprar);
        ivIconoPerfil = findViewById(R.id.ivIconoPerfil);
        ivIconoCarrito = findViewById(R.id.imageView3);
        tvBadgeCarrito = findViewById(R.id.tvBadgeCarrito);

        if (ivIconoPerfil != null) {
            ivIconoPerfil.setOnClickListener(v -> {
                startActivity(new Intent(CatalogoActivity.this, PerfilActivity.class));
            });
        }

        // BLOQUEO: Clic en Carrito superior
        if (ivIconoCarrito != null) {
            ivIconoCarrito.setOnClickListener(v -> {
                if (esInvitado) {
                    Toast.makeText(CatalogoActivity.this, "Modo Demo: Regístrate para comprar", Toast.LENGTH_LONG).show();
                } else {
                    abrirPantallaCarrito();
                }
            });
        }

        // 2. Configurar RecyclerView
        rvProductos.setLayoutManager(new LinearLayoutManager(this));
        listaProductos = new ArrayList<>();

        // PASAMOS LA VARIABLE esInvitado AL ADAPTADOR PARA BLOQUEAR LOS BOTONES "+"
        adapter = new ProductoAdapter(listaProductos, this::actualizarTotalBoton, esInvitado);
        rvProductos.setAdapter(adapter);

        // 3. Inicializar Firestore
        db = FirebaseFirestore.getInstance();
        cargarServiciosDesdeFirestore();

        // 4. BLOQUEO: Botón inferior
        if (btnComprar != null) {
            actualizarTotalBoton();
            btnComprar.setOnClickListener(v -> {
                if (esInvitado) {
                    Toast.makeText(CatalogoActivity.this, "Modo Demo: Regístrate para realizar compras", Toast.LENGTH_LONG).show();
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

    private void actualizarTotalBoton() {
        // SI ES INVITADO, CAMBIA EL TEXTO Y OCULTA EL BADGE
        if (esInvitado) {
            if (btnComprar != null) {
                btnComprar.setText("Modo Demo - Solo Visualización");
            }
            if (tvBadgeCarrito != null) {
                tvBadgeCarrito.setVisibility(View.GONE);
            }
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
                    }
                })
                .addOnFailureListener(e -> {
                    cargarServiciosFallback();
                });
    }

    private void cargarServiciosFallback() {
        listaProductos.clear();
        listaProductos.add(new Producto("Mantención General Bicicleta", "Taller Bicicletas", 25000, 15, "Revisión integral..."));
        listaProductos.add(new Producto("Regulación y Purga de Frenos", "Frenos Hidráulicos", 15000, 20, "Alineación de cálipers..."));
        adapter.notifyDataSetChanged();
    }

    private Producto mapearDocumentoAProducto(DocumentSnapshot doc) {
        try {
            Producto prod = doc.toObject(Producto.class);
            if (prod != null) {
                prod.setId(doc.getId());
                return prod;
            }
        } catch (Exception ignored) { }
        return new Producto(); // Simplificado por espacio, usa el tuyo original si quieres.
    }
}