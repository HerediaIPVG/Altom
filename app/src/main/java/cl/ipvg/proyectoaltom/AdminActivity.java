package cl.ipvg.proyectoaltom;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Panel exclusivo de Administración del Taller ALTOM.
 *
 * <p>Integra dos módulos protegidos únicamente para administradores autorizados:
 * <ol>
 *   <li><b>Servicios:</b> Creación, edición, precios, stock e imágenes del catálogo en tiempo real.</li>
 *   <li><b>Seguimiento Bicis:</b> Listado en tiempo real por usuario de las bicicletas ingresadas
 *       por <i>Mantención General</i> o <i>200hrs Suspensión</i>, permitiendo actualizar su estado
 *       (En espera, En proceso, Fase final, Terminada) y marcarlas como <b>Entregada</b> para
 *       que desaparezcan de la lista activa del taller.</li>
 * </ol>
 */
public class AdminActivity extends AppCompatActivity {

    /** Correo oficial del Administrador principal ALTOM. */
    private static final String CORREO_ADMIN = "dxxgxr.exe@gmail.com";

    private RecyclerView rvAdminProductos;
    private AdminProductoAdapter adapter;
    private List<Producto> listaProductos;

    private RecyclerView rvAdminEstados;
    private AdminEstadoAdapter estadoAdapter;
    private List<DocumentSnapshot> listaEstadosActivos;
    private ListenerRegistration estadosListener;
    private LinearLayout layoutSinEstadosAdmin;

    private FirebaseFirestore db;
    private ImageButton btnVolverAdmin;
    private Button btnNuevoServicio;
    private Button btnTabServicios;
    private Button btnTabEstados;

    // Variables para manejar la imagen seleccionada dentro del diálogo de edición de servicios
    private String imagenSeleccionadaActual = "";
    private ImageView ivPreviewDialogActual;
    private EditText etUrlDialogActual;
    private Spinner spImagenDialogActual;
    private boolean ignorarEventoSpinner = false;

    /** Selector de galería del dispositivo para cargar fotos de servicios. */
    private final ActivityResultLauncher<String> selectorGaleriaLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    procesarImagenDeGaleria(uri);
                }
            });

    /**
     * Inicializa el panel administrativo, verifica los permisos del usuario actual,
     * configura las pestañas de Servicios y Seguimiento de Bicicletas y activa las consultas.
     *
     * @param savedInstanceState Estado guardado de la instancia previa.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        db = FirebaseFirestore.getInstance();

        // 1. Verificar seguridad: solo administradores autorizados pueden permanecer aquí
        verificarPermisosAdministrador();

        // 2. Enlazar vistas de activity_admin.xml
        rvAdminProductos = findViewById(R.id.rvAdminProductos);
        rvAdminEstados = findViewById(R.id.rvAdminEstados);
        layoutSinEstadosAdmin = findViewById(R.id.layoutSinEstadosAdmin);
        btnVolverAdmin = findViewById(R.id.btnVolverAdmin);
        btnNuevoServicio = findViewById(R.id.btnNuevoServicio);
        btnTabServicios = findViewById(R.id.btnTabServicios);
        btnTabEstados = findViewById(R.id.btnTabEstados);

        btnVolverAdmin.setOnClickListener(v -> finish());
        btnNuevoServicio.setOnClickListener(v -> abrirDialogoEdicion(null));

        // 3. Configurar lista de Servicios
        listaProductos = new ArrayList<>();
        rvAdminProductos.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminProductoAdapter(listaProductos, this::abrirDialogoEdicion);
        rvAdminProductos.setAdapter(adapter);

        // 4. Configurar lista de Seguimiento de Bicicletas por Usuario
        listaEstadosActivos = new ArrayList<>();
        rvAdminEstados.setLayoutManager(new LinearLayoutManager(this));
        estadoAdapter = new AdminEstadoAdapter(
                listaEstadosActivos,
                new AdminEstadoAdapter.OnEstadoAdminListener() {
                    @Override
                    public void onCambiarEstadoClick(DocumentSnapshot doc) {
                        abrirSelectorEstadoBicicleta(doc);
                    }

                    @Override
                    public void onMarcarEntregadaClick(DocumentSnapshot doc) {
                        confirmarEntregaBicicleta(doc);
                    }
                }
        );
        rvAdminEstados.setAdapter(estadoAdapter);

        // 5. Configurar navegación entre pestañas
        btnTabServicios.setOnClickListener(v -> mostrarPestanaServicios());
        btnTabEstados.setOnClickListener(v -> mostrarPestanaEstados());

        // Iniciar mostrando pestaña Servicios y escuchando seguimientos en segundo plano
        mostrarPestanaServicios();
        cargarProductosAdmin();
        escucharSeguimientoBicicletasActivas();
    }

    /**
     * Comprueba que el usuario autenticado corresponda al administrador principal o a un
     * trabajador autorizado en Firestore. Si no tiene permisos, cierra la actividad.
     */
    private void verificarPermisosAdministrador() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.isAnonymous() || user.getEmail() == null) {
            Toast.makeText(this, "Acceso restringido solo para administradores", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String email = user.getEmail().trim();
        if (email.equalsIgnoreCase(CORREO_ADMIN)) {
            return;
        }

        db.collection("trabajadores")
                .whereEqualTo("correo", email)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot == null || querySnapshot.isEmpty()) {
                        Toast.makeText(this, "No tienes permisos de administrador", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(e -> finish());
    }

    /**
     * Activa la vista de gestión de Servicios del catálogo.
     */
    private void mostrarPestanaServicios() {
        btnTabServicios.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#F35600")));
        btnTabServicios.setTextColor(Color.WHITE);
        btnTabEstados.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#27272A")));
        btnTabEstados.setTextColor(Color.parseColor("#CCCCCC"));

        rvAdminProductos.setVisibility(View.VISIBLE);
        btnNuevoServicio.setVisibility(View.VISIBLE);
        rvAdminEstados.setVisibility(View.GONE);
        if (layoutSinEstadosAdmin != null) {
            layoutSinEstadosAdmin.setVisibility(View.GONE);
        }
    }

    /**
     * Activa la vista de Seguimiento de Bicicletas por Usuario.
     */
    private void mostrarPestanaEstados() {
        btnTabEstados.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#F35600")));
        btnTabEstados.setTextColor(Color.WHITE);
        btnTabServicios.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#27272A")));
        btnTabServicios.setTextColor(Color.parseColor("#CCCCCC"));

        rvAdminProductos.setVisibility(View.GONE);
        btnNuevoServicio.setVisibility(View.GONE);

        if (listaEstadosActivos.isEmpty()) {
            rvAdminEstados.setVisibility(View.GONE);
            if (layoutSinEstadosAdmin != null) {
                layoutSinEstadosAdmin.setVisibility(View.VISIBLE);
            }
        } else {
            rvAdminEstados.setVisibility(View.VISIBLE);
            if (layoutSinEstadosAdmin != null) {
                layoutSinEstadosAdmin.setVisibility(View.GONE);
            }
        }
    }

    /**
     * Suscribe al administrador en tiempo real a todos los registros de bicicletas en taller
     * que aún no han sido entregadas ({@code entregada == false}). Cuando una bicicleta se
     * marca como entregada, desaparece automáticamente de esta lista.
     */
    private void escucharSeguimientoBicicletasActivas() {
        estadosListener = db.collection("estado")
                .whereEqualTo("entregada", false)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Toast.makeText(this, "Error al cargar seguimiento: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }

                    listaEstadosActivos.clear();
                    if (snapshots != null) {
                        listaEstadosActivos.addAll(snapshots.getDocuments());
                        // Ordenar del ingreso más reciente al más antiguo
                        listaEstadosActivos.sort((d1, d2) -> {
                            Timestamp t1 = d1.getTimestamp("fechaIngreso");
                            Timestamp t2 = d2.getTimestamp("fechaIngreso");
                            long s1 = (t1 != null) ? t1.getSeconds() : 0L;
                            long s2 = (t2 != null) ? t2.getSeconds() : 0L;
                            return Long.compare(s2, s1);
                        });
                    }

                    estadoAdapter.notifyDataSetChanged();

                    // Actualizar contador dinámico en la pestaña
                    if (btnTabEstados != null) {
                        btnTabEstados.setText("Seguimiento Bicis (" + listaEstadosActivos.size() + ")");
                    }

                    // Si la pestaña de seguimiento está abierta, refrescar visibilidad vacía/lista
                    if (rvAdminProductos.getVisibility() == View.GONE) {
                        mostrarPestanaEstados();
                    }
                });
    }

    /**
     * Abre un diálogo para que el administrador elija la nueva fase de reparación
     * o marque directamente la bicicleta como Entregada.
     *
     * @param doc Documento de Firestore correspondiente al seguimiento del cliente.
     */
    private void abrirSelectorEstadoBicicleta(DocumentSnapshot doc) {
        String clienteNombre = doc.getString("clienteNombre") != null ? doc.getString("clienteNombre") : "Cliente";
        String bicicleta = doc.getString("bicicleta") != null ? doc.getString("bicicleta") : "Bicicleta";

        String[] opcionesEstado = {
                "1. En espera (25%)",
                "2. En proceso (50%)",
                "3. Fase final (75%)",
                "4. Terminada - Lista para retiro (100%)",
                "5. Entregada (Finalizar y sacar de la lista)"
        };

        new AlertDialog.Builder(this)
                .setTitle("Actualizar estado: " + clienteNombre)
                .setItems(opcionesEstado, (dialog, which) -> {
                    int nuevaFase = which + 1;
                    if (nuevaFase == 5) {
                        confirmarEntregaBicicleta(doc);
                    } else {
                        actualizarFaseEnFirestore(doc.getId(), nuevaFase, false);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /**
     * Solicita confirmación antes de marcar una bicicleta como "Entregada",
     * acción que notifica al cliente como Entregada y retira el ítem de la lista activa.
     *
     * @param doc Documento de Firestore correspondiente al seguimiento del cliente.
     */
    private void confirmarEntregaBicicleta(DocumentSnapshot doc) {
        String clienteNombre = doc.getString("clienteNombre") != null ? doc.getString("clienteNombre") : "el cliente";
        String bicicleta = doc.getString("bicicleta") != null ? doc.getString("bicicleta") : "la bicicleta";

        new AlertDialog.Builder(this)
                .setTitle("Confirmar Entrega")
                .setMessage("¿Confirmas que " + bicicleta + " de " + clienteNombre +
                        " fue entregada?\n\nAl cliente le aparecerá como 'Entregada' y saldrá de esta lista pendiente.")
                .setPositiveButton("Sí, Marcar Entregada", (dialog, which) ->
                        actualizarFaseEnFirestore(doc.getId(), 5, true)
                )
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /**
     * Persiste el cambio de fase o entrega en Cloud Firestore.
     *
     * @param docId     ID del documento en la colección {@code estado}.
     * @param nuevaFase Fase numérica (1 a 5).
     * @param entregada {@code true} si el servicio finalizó y fue entregado al cliente.
     */
    private void actualizarFaseEnFirestore(String docId, int nuevaFase, boolean entregada) {
        String textoFase;
        switch (nuevaFase) {
            case 1:
                textoFase = "En espera";
                break;
            case 2:
                textoFase = "En proceso";
                break;
            case 3:
                textoFase = "Fase final";
                break;
            case 4:
                textoFase = "Terminada";
                break;
            default:
                textoFase = "Entregada";
                break;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("fase", nuevaFase);
        updates.put("estadoTexto", textoFase);
        updates.put("entregada", entregada);
        updates.put("fechaActualizacion", Timestamp.now());
        if (entregada) {
            updates.put("fechaEntrega", Timestamp.now());
        }

        db.collection("estado").document(docId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    String msg = entregada
                            ? "Bicicleta marcada como Entregada y retirada de la lista"
                            : "Estado actualizado a: " + textoFase;
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al actualizar estado: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }

    /**
     * Procesa una imagen elegida desde la galería, la redimensiona y la codifica en Base64.
     *
     * @param uri URI de la imagen seleccionada por el administrador.
     */
    private void procesarImagenDeGaleria(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            Bitmap original = BitmapFactory.decodeStream(inputStream);
            if (inputStream != null) inputStream.close();

            if (original == null) {
                Toast.makeText(this, "No se pudo leer la imagen", Toast.LENGTH_SHORT).show();
                return;
            }

            int maxDim = 320;
            int width = original.getWidth();
            int height = original.getHeight();
            float scale = Math.min((float) maxDim / width, (float) maxDim / height);
            int newW = Math.max(1, Math.round(width * scale));
            int newH = Math.max(1, Math.round(height * scale));

            Bitmap redimensionada = Bitmap.createScaledBitmap(original, newW, newH, true);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            redimensionada.compress(Bitmap.CompressFormat.JPEG, 75, baos);
            byte[] bytes = baos.toByteArray();

            imagenSeleccionadaActual = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP);

            if (ivPreviewDialogActual != null) {
                ivPreviewDialogActual.setImageBitmap(redimensionada);
            }
            if (etUrlDialogActual != null) {
                etUrlDialogActual.setText("");
            }
            if (spImagenDialogActual != null) {
                ignorarEventoSpinner = true;
                spImagenDialogActual.setSelection(0);
            }

            Toast.makeText(this, "Foto cargada. Presiona Guardar Cambios", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Error al procesar imagen: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Carga todos los servicios registrados en la colección {@code servicios} de Firestore.
     */
    private void cargarProductosAdmin() {
        db.collection("servicios").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        subirServiciosInicialesAFirebase();
                        return;
                    }

                    listaProductos.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Producto prod = mapearDocumentoSeguro(doc);
                        if (prod != null) {
                            listaProductos.add(prod);
                        }
                    }
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error Firebase: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }

    /**
     * Puebla la colección {@code servicios} con el catálogo base si aún está vacía.
     */
    private void subirServiciosInicialesAFirebase() {
        List<Producto> iniciales = new ArrayList<>();
        iniciales.add(new Producto("Mantención General", "Taller Bicicletas", 25000, 15, "Revisión integral, desarme, limpieza profunda, lubricación de rodamientos y ajuste de cambios y frenos."));
        iniciales.add(new Producto("200hrs Suspensión", "Horquillas y Amortiguadores", 30000, 8, "Servicio completo 200hrs: limpieza de barras, cambio de retenes, guardapolvos y fluido hidráulico RockShox / Fox / Suntour."));
        iniciales.add(new Producto("Regulación y Purga de Frenos", "Frenos Hidráulicos / Disco", 15000, 20, "Alineación de cálipers, cambio y purga de líquido de frenos mineral/DOT y reemplazo de pastillas."));
        iniciales.add(new Producto("Centrado y Tensado de Ruedas", "Ruedas y Neumáticos", 12000, 12, "Calibración y alineación milimétrica de rayos para llantas de aluminio y carbono con tensiómetro."));
        iniciales.add(new Producto("Ajuste de Transmisión Completa", "Transmisión y Cambios", 10000, 25, "Sincronización de piñones, pata de cambio Shimano / SRAM y regulación de cables y fundas."));

        final int[] subidos = {0};
        for (Producto p : iniciales) {
            Map<String, Object> data = new HashMap<>();
            data.put("nombre", p.getNombre());
            data.put("categoria", p.getCategoria());
            data.put("precio", p.getPrecio());
            data.put("stock", p.getStock());
            data.put("descripcion", p.getDescripcion());
            data.put("activo", true);
            data.put("imagenUrl", "");

            db.collection("servicios").add(data).addOnSuccessListener(docRef -> {
                subidos[0]++;
                if (subidos[0] == iniciales.size()) {
                    Toast.makeText(this, "Catálogo sincronizado con Firebase", Toast.LENGTH_SHORT).show();
                    cargarProductosAdmin();
                }
            });
        }
    }

    /**
     * Mapea de forma segura un documento de Firestore a un objeto {@link Producto}.
     */
    private Producto mapearDocumentoSeguro(DocumentSnapshot doc) {
        Producto prod = new Producto();
        prod.setId(doc.getId());
        prod.setNombre(doc.getString("nombre") != null ? doc.getString("nombre") : "Servicio ALTOM");
        prod.setCategoria(doc.getString("categoria") != null ? doc.getString("categoria") : "Taller");
        prod.setDescripcion(doc.getString("descripcion") != null ? doc.getString("descripcion") : "");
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

    /**
     * Abre el diálogo modal para crear o editar un servicio del catálogo.
     *
     * @param producto Servicio a editar, o {@code null} si se creará uno nuevo.
     */
    private void abrirDialogoEdicion(Producto producto) {
        boolean esNuevo = (producto == null);

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_editar_producto);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        TextView tvTitulo = dialog.findViewById(R.id.tvTituloDialogAdmin);
        ImageView ivPreview = dialog.findViewById(R.id.ivPreviewAdmin);
        Button btnGaleria = dialog.findViewById(R.id.btnSeleccionarGaleria);
        Spinner spImagen = dialog.findViewById(R.id.spEditImagen);
        EditText etImagenUrl = dialog.findViewById(R.id.etEditImagenUrl);
        EditText etNombre = dialog.findViewById(R.id.etEditNombre);
        EditText etCategoria = dialog.findViewById(R.id.etEditCategoria);
        EditText etPrecio = dialog.findViewById(R.id.etEditPrecio);
        EditText etStock = dialog.findViewById(R.id.etEditStock);
        EditText etDescripcion = dialog.findViewById(R.id.etEditDescripcion);
        SwitchCompat switchActivo = dialog.findViewById(R.id.switchEditActivo);
        Button btnGuardar = dialog.findViewById(R.id.btnGuardarCambios);
        Button btnCancelar = dialog.findViewById(R.id.btnCancelarEdit);

        ivPreviewDialogActual = ivPreview;
        etUrlDialogActual = etImagenUrl;
        spImagenDialogActual = spImagen;

        String[] opcionesTexto = {
                "Automática / Foto Galería",
                "Ícono: Suspensión",
                "Ícono: Frenos",
                "Ícono: Mantención General",
                "Ícono: Mantención Taller"
        };
        String[] opcionesClave = {"", "suspencion", "frenos", "mantencion_general", "mantencion"};

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, opcionesTexto);
        spImagen.setAdapter(spinnerAdapter);

        if (esNuevo) {
            tvTitulo.setText("Nuevo Servicio / Producto");
            switchActivo.setChecked(true);
            imagenSeleccionadaActual = "";
            ivPreview.setImageResource(R.drawable.mantencion);
        } else {
            tvTitulo.setText("Editar Servicio / Producto");
            etNombre.setText(producto.getNombre());
            etCategoria.setText(producto.getCategoria());
            etPrecio.setText(String.format(Locale.US, "%.0f", producto.getPrecio()));
            etStock.setText(String.valueOf(producto.getStock()));
            etDescripcion.setText(producto.getDescripcion());
            switchActivo.setChecked(producto.isActivo());

            imagenSeleccionadaActual = producto.getImagenUrl() != null ? producto.getImagenUrl() : "";

            if (imagenSeleccionadaActual.startsWith("data:image")) {
                try {
                    String pureBase64 = imagenSeleccionadaActual.substring(imagenSeleccionadaActual.indexOf(",") + 1);
                    byte[] decodedBytes = Base64.decode(pureBase64, Base64.DEFAULT);
                    Bitmap bmp = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                    if (bmp != null) ivPreview.setImageBitmap(bmp);
                } catch (Exception ignored) {
                    ivPreview.setImageResource(R.drawable.mantencion);
                }
            } else if (imagenSeleccionadaActual.startsWith("http")) {
                etImagenUrl.setText(imagenSeleccionadaActual);
                Glide.with(this).load(imagenSeleccionadaActual).centerCrop().placeholder(R.drawable.mantencion).into(ivPreview);
            } else {
                ignorarEventoSpinner = true;
                for (int i = 0; i < opcionesClave.length; i++) {
                    if (opcionesClave[i].equals(imagenSeleccionadaActual)) {
                        spImagen.setSelection(i);
                        break;
                    }
                }
                actualizarPreviewDesdeClave(ivPreview, imagenSeleccionadaActual, producto.getNombre());
            }
        }

        spImagen.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (ignorarEventoSpinner) {
                    ignorarEventoSpinner = false;
                    return;
                }
                if (position > 0) {
                    imagenSeleccionadaActual = opcionesClave[position];
                    etImagenUrl.setText("");
                    actualizarPreviewDesdeClave(ivPreview, imagenSeleccionadaActual, etNombre.getText().toString());
                } else if (!imagenSeleccionadaActual.startsWith("data:image")) {
                    imagenSeleccionadaActual = "";
                    actualizarPreviewDesdeClave(ivPreview, "", etNombre.getText().toString());
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        btnGaleria.setOnClickListener(v -> selectorGaleriaLauncher.launch("image/*"));
        btnCancelar.setOnClickListener(v -> dialog.dismiss());

        btnGuardar.setOnClickListener(v -> {
            String nuevoNombre = etNombre.getText().toString().trim();
            String nuevaCategoria = etCategoria.getText().toString().trim();
            String precioStr = etPrecio.getText().toString().trim().replace(",", ".");
            String stockStr = etStock.getText().toString().trim();
            String nuevaDesc = etDescripcion.getText().toString().trim();
            String urlManual = etImagenUrl.getText().toString().trim();
            boolean estaActivo = switchActivo.isChecked();

            if (nuevoNombre.isEmpty() || precioStr.isEmpty() || stockStr.isEmpty()) {
                Toast.makeText(this, "Completa nombre, precio y stock", Toast.LENGTH_SHORT).show();
                return;
            }

            double nuevoPrecio;
            int nuevoStock;
            try {
                nuevoPrecio = Double.parseDouble(precioStr);
                nuevoStock = Integer.parseInt(stockStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Ingresa números válidos en precio y stock", Toast.LENGTH_SHORT).show();
                return;
            }

            String imagenFinal = !urlManual.isEmpty() ? urlManual : imagenSeleccionadaActual;

            Map<String, Object> datos = new HashMap<>();
            datos.put("nombre", nuevoNombre);
            datos.put("categoria", nuevaCategoria.isEmpty() ? "Servicios ALTOM" : nuevaCategoria);
            datos.put("precio", nuevoPrecio);
            datos.put("stock", nuevoStock);
            datos.put("descripcion", nuevaDesc);
            datos.put("activo", estaActivo);
            datos.put("imagenUrl", imagenFinal);

            if (esNuevo) {
                db.collection("servicios").add(datos)
                        .addOnSuccessListener(docRef -> {
                            Toast.makeText(this, "Servicio creado con éxito", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            cargarProductosAdmin();
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(this, "Error al crear: " + e.getMessage(), Toast.LENGTH_LONG).show()
                        );
            } else {
                db.collection("servicios").document(producto.getId())
                        .update(datos)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(this, "Cambios guardados en tiempo real", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            cargarProductosAdmin();
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(this, "Error al guardar: " + e.getMessage(), Toast.LENGTH_LONG).show()
                        );
            }
        });

        dialog.show();
    }

    /**
     * Actualiza la imagen de vista previa en el diálogo según la clave o el nombre del servicio.
     */
    private void actualizarPreviewDesdeClave(ImageView iv, String clave, String nombreProducto) {
        if ("suspencion".equals(clave)) {
            iv.setImageResource(R.drawable.suspencion);
        } else if ("frenos".equals(clave)) {
            iv.setImageResource(R.drawable.frenos);
        } else if ("mantencion_general".equals(clave)) {
            iv.setImageResource(R.drawable.mantencion_general);
        } else if ("mantencion".equals(clave)) {
            iv.setImageResource(R.drawable.mantencion);
        } else {
            String n = nombreProducto != null ? nombreProducto.toLowerCase() : "";
            if (n.contains("suspensión") || n.contains("suspension") || n.contains("suspens")) {
                iv.setImageResource(R.drawable.suspencion);
            } else if (n.contains("freno")) {
                iv.setImageResource(R.drawable.frenos);
            } else if (n.contains("general")) {
                iv.setImageResource(R.drawable.mantencion_general);
            } else {
                iv.setImageResource(R.drawable.mantencion);
            }
        }
    }

    /**
     * Libera el listener en tiempo real de Firestore al cerrar el panel de administración.
     */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (estadosListener != null) {
            estadosListener.remove();
        }
    }
}