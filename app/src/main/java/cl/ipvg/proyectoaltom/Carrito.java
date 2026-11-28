package cl.ipvg.proyectoaltom;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Actividad encargada de gestionar el carrito de compras, la pasarela de pago simulada
 * (Webpay Plus / Mercado Pago), el registro de pedidos en Cloud Firestore, el envío de
 * comprobantes por correo electrónico y la activación automática del seguimiento de
 * bicicleta cuando se contrata "Mantención General" o servicios de "200hrs".
 */
public class Carrito extends AppCompatActivity {

    public static List<Producto> productosSeleccionados = new ArrayList<>();
    public static List<Producto> historialPedidos = new ArrayList<>();

    private RecyclerView rvProductosCarrito;
    private TextView tvPrecioTotal, tvCantidadTotalItems, tvSubtituloCarrito;
    private CardView layoutCarroVacio, layoutFooterCarrito;
    private Button btnConfirmarCompra, btnVaciarCarro, btnIrAlCatalogo;
    private ImageButton btnVolverCatalogo;
    private CarritoAdapter adapter;
    private List<Producto> listaCarro;
    private FirebaseFirestore db;

    public static void agregarProducto(Producto p) {
        CarritoManager.getInstance().agregarProducto(p);
    }

    public static int calcularTotal() {
        return (int) Math.round(CarritoManager.getInstance().obtenerTotal());
    }

    public static void limpiarCarrito() {
        CarritoManager.getInstance().vaciarCarrito();
    }

    public static void confirmarCompra() {
        CarritoManager.getInstance().registrarCompraEnHistorial();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_carrito);

        db = FirebaseFirestore.getInstance();

        rvProductosCarrito = findViewById(R.id.rvProductosCarrito);
        tvPrecioTotal = findViewById(R.id.tvPrecioTotal);
        tvCantidadTotalItems = findViewById(R.id.tvCantidadTotalItems);
        tvSubtituloCarrito = findViewById(R.id.tvSubtituloCarrito);
        layoutCarroVacio = findViewById(R.id.layoutCarroVacio);
        layoutFooterCarrito = findViewById(R.id.layoutFooterCarrito);
        btnConfirmarCompra = findViewById(R.id.btnConfirmarCompra);
        btnVaciarCarro = findViewById(R.id.btnVaciarCarro);
        btnIrAlCatalogo = findViewById(R.id.btnIrAlCatalogo);
        btnVolverCatalogo = findViewById(R.id.btnVolverCatalogo);

        if (btnVolverCatalogo != null) {
            btnVolverCatalogo.setOnClickListener(v -> finish());
        }

        if (btnIrAlCatalogo != null) {
            btnIrAlCatalogo.setOnClickListener(v -> finish());
        }

        listaCarro = CarritoManager.getInstance().getProductos();

        rvProductosCarrito.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CarritoAdapter(listaCarro);
        rvProductosCarrito.setAdapter(adapter);

        actualizarVista();

        btnVaciarCarro.setOnClickListener(v -> {
            if (listaCarro.isEmpty()) return;

            List<Producto> respaldo = new ArrayList<>();
            for (Producto p : listaCarro) {
                respaldo.add(p.copiar());
            }

            CarritoManager.getInstance().vaciarCarrito();
            actualizarVista();

            View rootView = findViewById(R.id.rootCarrito);
            Snackbar snackbar = Snackbar.make(
                    rootView != null ? rootView : v,
                    "Se vació tu carrito de compras",
                    Snackbar.LENGTH_LONG
            );
            snackbar.setBackgroundTint(Color.parseColor("#212121"));
            snackbar.setTextColor(Color.WHITE);
            snackbar.setActionTextColor(Color.parseColor("#F35600"));
            snackbar.setAction("Deshacer", view -> {
                CarritoManager.getInstance().restaurarProductos(respaldo);
                actualizarVista();
            });
            snackbar.show();
        });

        btnConfirmarCompra.setOnClickListener(v -> {
            if (listaCarro.isEmpty()) {
                Toast.makeText(this, "Tu carrito está vacío", Toast.LENGTH_SHORT).show();
                return;
            }
            abrirPasarelaWebpayPlus();
        });
    }

    private void abrirPasarelaWebpayPlus() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_webpay_pago);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.94),
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }

        LinearLayout layoutFormulario = dialog.findViewById(R.id.layoutFormularioPago);
        LinearLayout layoutCargando = dialog.findViewById(R.id.layoutCargandoPago);
        LinearLayout layoutVoucher = dialog.findViewById(R.id.layoutVoucherExito);
        LinearLayout layoutRechazo = dialog.findViewById(R.id.layoutRechazoPago);

        TextView tvMontoWebpay = dialog.findViewById(R.id.tvMontoWebpay);
        TextView tvTipoTarjetaVisual = dialog.findViewById(R.id.tvTipoTarjetaVisual);
        TextView tvBancoVisual = dialog.findViewById(R.id.tvBancoVisual);
        TextView tvNumeroTarjetaVisual = dialog.findViewById(R.id.tvNumeroTarjetaVisual);
        TextView tvTitularVisual = dialog.findViewById(R.id.tvTitularVisual);
        TextView tvEstadoCargaPago = dialog.findViewById(R.id.tvEstadoCargaPago);
        TextView tvDetalleVoucher = dialog.findViewById(R.id.tvDetalleVoucher);
        TextView tvMotivoRechazo = dialog.findViewById(R.id.tvMotivoRechazo);

        RadioGroup rgMetodoPago = dialog.findViewById(R.id.rgMetodoPago);
        RadioButton rbDebito = dialog.findViewById(R.id.rbDebito);
        RadioButton rbCredito = dialog.findViewById(R.id.rbCredito);
        RadioButton rbMercadoPago = dialog.findViewById(R.id.rbMercadoPago);

        Button btnProcesar = dialog.findViewById(R.id.btnProcesarPagoWebpay);
        Button btnSimularRechazo = dialog.findViewById(R.id.btnSimularRechazo);
        Button btnCancelar = dialog.findViewById(R.id.btnCancelarWebpay);
        Button btnFinalizar = dialog.findViewById(R.id.btnFinalizarVoucher);
        Button btnReintentar = dialog.findViewById(R.id.btnReintentarPago);
        Button btnCerrarRechazo = dialog.findViewById(R.id.btnCerrarRechazo);

        double total = CarritoManager.getInstance().obtenerTotal();
        String totalFormateado = String.format(Locale.US, "$%,.0f CLP", total).replace(",", ".");
        if (tvMontoWebpay != null) tvMontoWebpay.setText(totalFormateado);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String nombreUsuario = (user != null && user.getDisplayName() != null && !user.getDisplayName().isEmpty())
                ? user.getDisplayName() : "CLIENTE ALTOM";
        if (tvTitularVisual != null) tvTitularVisual.setText(nombreUsuario.toUpperCase());

        if (rgMetodoPago != null) {
            rgMetodoPago.setOnCheckedChangeListener((group, checkedId) -> {
                if (checkedId == R.id.rbDebito) {
                    if (tvTipoTarjetaVisual != null) tvTipoTarjetaVisual.setText("REDCOMPRA / DÉBITO");
                    if (tvBancoVisual != null) tvBancoVisual.setText("BancoEstado (CuentaRUT)");
                    if (tvNumeroTarjetaVisual != null) tvNumeroTarjetaVisual.setText("6623  4567  8901  2345");
                    if (btnProcesar != null) btnProcesar.setText("Pagar con Redcompra Webpay");
                } else if (checkedId == R.id.rbCredito) {
                    if (tvTipoTarjetaVisual != null) tvTipoTarjetaVisual.setText("CRÉDITO / VISA");
                    if (tvBancoVisual != null) tvBancoVisual.setText("Banco Santander Chile");
                    if (tvNumeroTarjetaVisual != null) tvNumeroTarjetaVisual.setText("4524  1234  5678  9012");
                    if (btnProcesar != null) btnProcesar.setText("Pagar con Tarjeta de Crédito");
                } else if (checkedId == R.id.rbMercadoPago) {
                    if (tvTipoTarjetaVisual != null) tvTipoTarjetaVisual.setText("MERCADO PAGO CHILE");
                    if (tvBancoVisual != null) tvBancoVisual.setText("Billetera Digital");
                    if (tvNumeroTarjetaVisual != null) tvNumeroTarjetaVisual.setText("5412  8901  2345  6789");
                    if (btnProcesar != null) btnProcesar.setText("Pagar con Mercado Pago");
                }
            });
        }

        if (btnProcesar != null) {
            btnProcesar.setOnClickListener(v -> {
                layoutFormulario.setVisibility(View.GONE);
                layoutCargando.setVisibility(View.VISIBLE);
                dialog.setCancelable(false);

                Handler handler = new Handler(Looper.getMainLooper());
                if (tvEstadoCargaPago != null) tvEstadoCargaPago.setText("Conectando con Transbank...");

                handler.postDelayed(() -> {
                    if (tvEstadoCargaPago != null) tvEstadoCargaPago.setText("Autorizando transacción con el banco...");
                }, 800);

                handler.postDelayed(() -> {
                    String metodoSeleccionado = "Webpay Plus - Débito Redcompra";
                    String ultimos4 = "2345";
                    if (rbCredito != null && rbCredito.isChecked()) {
                        metodoSeleccionado = "Webpay Plus - Tarjeta de Crédito";
                        ultimos4 = "9012";
                    } else if (rbMercadoPago != null && rbMercadoPago.isChecked()) {
                        metodoSeleccionado = "Mercado Pago Chile";
                        ultimos4 = "6789";
                    }

                    int codigoAuth = (int) (Math.random() * 900000) + 100000;
                    String buyOrder = "ALTOM-" + ((int) (Math.random() * 900000) + 100000);
                    String fechaHoraActual = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date());

                    guardarPedidoEnFirebase(buyOrder, String.valueOf(codigoAuth), metodoSeleccionado, ultimos4, total);

                    String voucher = "====================================\n" +
                            "       VOUCHER WEBPAY PLUS\n" +
                            "   TRANSBANK SANTIAGO DE CHILE\n" +
                            "====================================\n" +
                            "Comercio:       Taller ALTOM SpA\n" +
                            "RUT Comercio:   77.419.820-K\n" +
                            "Orden Compra:   " + buyOrder + "\n" +
                            "Fecha / Hora:   " + fechaHoraActual + "\n" +
                            "Medio de Pago:  " + metodoSeleccionado + "\n" +
                            "Tarjeta:        **** **** **** " + ultimos4 + "\n" +
                            "Código Autoriz: " + codigoAuth + "\n" +
                            "Tipo Transacc:  Venta Aprobada (0)\n" +
                            "Total Pagado:   " + totalFormateado + "\n" +
                            "====================================\n" +
                            "RESPUESTA:      TRANSACCIÓN EXITOSA\n" +
                            "====================================";

                    if (tvDetalleVoucher != null) tvDetalleVoucher.setText(voucher);

                    layoutCargando.setVisibility(View.GONE);
                    layoutVoucher.setVisibility(View.VISIBLE);
                    dialog.setCancelable(true);
                }, 1800);
            });
        }

        if (btnSimularRechazo != null) {
            btnSimularRechazo.setOnClickListener(v -> {
                layoutFormulario.setVisibility(View.GONE);
                layoutCargando.setVisibility(View.VISIBLE);
                dialog.setCancelable(false);

                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    layoutCargando.setVisibility(View.GONE);
                    layoutRechazo.setVisibility(View.VISIBLE);
                    if (tvMotivoRechazo != null) {
                        tvMotivoRechazo.setText("El banco emisor rechazó la operación.\nMotivo: Código -1 (Fondos insuficientes o límite diario excedido).");
                    }
                    dialog.setCancelable(true);
                }, 1200);
            });
        }

        if (btnReintentar != null) {
            btnReintentar.setOnClickListener(v -> {
                layoutRechazo.setVisibility(View.GONE);
                layoutFormulario.setVisibility(View.VISIBLE);
            });
        }

        if (btnCerrarRechazo != null) {
            btnCerrarRechazo.setOnClickListener(v -> dialog.dismiss());
        }

        if (btnCancelar != null) {
            btnCancelar.setOnClickListener(v -> dialog.dismiss());
        }

        if (btnFinalizar != null) {
            btnFinalizar.setOnClickListener(v -> {
                FirebaseUser usuarioActual = FirebaseAuth.getInstance().getCurrentUser();
                String correoCliente = (usuarioActual != null && usuarioActual.getEmail() != null) ? usuarioActual.getEmail() : "";
                String nombreCli = (usuarioActual != null && usuarioActual.getDisplayName() != null) ? usuarioActual.getDisplayName() : "CLIENTE ALTOM";
                String fechaHoraActual = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date());

                String cuerpoVoucherCliente = "Hola " + nombreCli + ",\n\n" +
                        "¡Gracias por tu pago en Taller ALTOM!\n\n" +
                        "====================================\n" +
                        "       VOUCHER WEBPAY PLUS\n" +
                        "   TRANSBANK SANTIAGO DE CHILE\n" +
                        "====================================\n" +
                        "Comercio:       Taller ALTOM SpA\n" +
                        "RUT Comercio:   77.419.820-K\n" +
                        "Fecha / Hora:   " + fechaHoraActual + "\n" +
                        "Total Pagado:   " + totalFormateado + "\n" +
                        "====================================\n" +
                        "RESPUESTA:      TRANSACCIÓN EXITOSA\n" +
                        "====================================\n\n" +
                        "Hemos registrado tu orden con éxito. Nos pondremos en contacto contigo para coordinar el trabajo.\n" +
                        "Saludos cordiales,\nEquipo Taller ALTOM";

                if (!correoCliente.isEmpty()) {
                    EnviarCorreo.enviar(
                            correoCliente,
                            "Comprobante de Pago - Taller ALTOM",
                            cuerpoVoucherCliente
                    );
                }

                FirebaseFirestore.getInstance().collection("trabajadores")
                        .get()
                        .addOnSuccessListener(queryDocumentSnapshots -> {
                            for (DocumentSnapshot doc : queryDocumentSnapshots) {
                                String correoTrabajador = doc.getString("correo");
                                if (correoTrabajador != null && !correoTrabajador.isEmpty()) {
                                    String cuerpoAvisoTrabajador = "¡ALERTA DE NUEVO PEDIDO!\n\n" +
                                            "Se ha registrado una venta exitosa en el sistema.\n\n" +
                                            "------------------------------------\n" +
                                            "Cliente:        " + nombreCli + "\n" +
                                            "Correo Cliente: " + correoCliente + "\n" +
                                            "Fecha / Hora:   " + fechaHoraActual + "\n" +
                                            "Monto Total:    " + totalFormateado + "\n" +
                                            "------------------------------------\n\n" +
                                            "Por favor, procedan a revisar el pedido para coordinar el trabajo con el cliente.\n" +
                                            "Sistema Automático - Taller ALTOM";

                                    EnviarCorreo.enviar(
                                            correoTrabajador,
                                            "[NUEVO PEDIDO] - Taller ALTOM",
                                            cuerpoAvisoTrabajador
                                    );
                                }
                            }
                        })
                        .addOnFailureListener(Throwable::printStackTrace);

                dialog.dismiss();
                CarritoManager.getInstance().registrarCompraEnHistorial();
                actualizarVista();
                Toast.makeText(Carrito.this, "¡Pago exitoso! Correos de notificación enviados.", Toast.LENGTH_LONG).show();
                finish();
            });
        }

        dialog.show();
    }

    private void guardarPedidoEnFirebase(String buyOrder, String authCode, String metodoPago, String ultimos4, double total) {
        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        String usuarioId = (usuario != null) ? usuario.getUid() : "invitado_demo";
        String correoCliente = (usuario != null && usuario.getEmail() != null) ? usuario.getEmail() : "cliente@altom.cl";
        String nombreCliente = (usuario != null && usuario.getDisplayName() != null && !usuario.getDisplayName().isEmpty())
                ? usuario.getDisplayName()
                : correoCliente;

        Map<String, Object> nuevoPedido = new HashMap<>();
        nuevoPedido.put("usuarioId", usuarioId);
        nuevoPedido.put("correoCliente", correoCliente);
        nuevoPedido.put("nombreCliente", nombreCliente);
        nuevoPedido.put("total", total);
        nuevoPedido.put("cantidadItems", CarritoManager.getInstance().obtenerCantidadTotalItems());
        nuevoPedido.put("fecha", Timestamp.now());
        nuevoPedido.put("estado", "Pagado (" + metodoPago + ")");
        nuevoPedido.put("codigoAutorizacion", authCode);
        nuevoPedido.put("ordenCompra", buyOrder);
        nuevoPedido.put("metodoPago", metodoPago);
        nuevoPedido.put("tarjeta", "**** **** **** " + ultimos4);

        List detalleServicios = new ArrayList();
        for (Producto p : listaCarro) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", p.getId() != null ? p.getId() : "");
            item.put("nombre", p.getNombre() != null ? p.getNombre() : "Servicio");
            item.put("precio", p.getPrecio());
            item.put("cantidad", p.getCantidad());
            item.put("subtotal", p.getSubtotal());
            detalleServicios.add(item);

            if (usuario != null && !usuario.isAnonymous() && esServicioConSeguimiento(p.getNombre())) {
                crearSeguimientoBicicletaEnFirebase(usuarioId, nombreCliente, correoCliente, p, buyOrder);
            }
        }
        nuevoPedido.put("items", detalleServicios);

        db.collection("pedidos")
                .add(nuevoPedido)
                .addOnFailureListener(Throwable::printStackTrace);
    }

    private boolean esServicioConSeguimiento(String nombreServicio) {
        if (nombreServicio == null) return false;
        String normalizado = Normalizer.normalize(nombreServicio, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();

        boolean esMantencionGeneral = normalizado.contains("mantencion general")
                || normalizado.contains("mantenimiento general");
        boolean esServicio200Hrs = normalizado.contains("200");

        return esMantencionGeneral || esServicio200Hrs;
    }

    private void crearSeguimientoBicicletaEnFirebase(String uidCliente,
                                                     String nombreCliente,
                                                     String correoCliente,
                                                     Producto producto,
                                                     String buyOrder) {
        int unidades = Math.max(1, producto.getCantidad());
        String nombreBase = producto.getNombre() != null ? producto.getNombre() : "Servicio de Taller";

        for (int i = 1; i <= unidades; i++) {
            String etiquetaServicio = (unidades > 1)
                    ? nombreBase + " (Bicicleta #" + i + ")"
                    : nombreBase;

            Map<String, Object> seguimiento = new HashMap<>();
            seguimiento.put("clienteId", uidCliente);
            seguimiento.put("clienteNombre", nombreCliente);
            seguimiento.put("clienteCorreo", correoCliente);
            seguimiento.put("bicicleta", etiquetaServicio);
            seguimiento.put("servicio", nombreBase);
            seguimiento.put("ordenCompra", buyOrder);
            seguimiento.put("fase", 1);
            seguimiento.put("estadoTexto", "En espera");
            seguimiento.put("entregada", false);
            seguimiento.put("fechaIngreso", Timestamp.now());
            seguimiento.put("fechaActualizacion", Timestamp.now());

            db.collection("estado")
                    .add(seguimiento)
                    .addOnSuccessListener(docRef ->
                            Toast.makeText(Carrito.this, "Seguimiento de taller activado", Toast.LENGTH_SHORT).show()
                    )
                    .addOnFailureListener(e ->
                            Toast.makeText(Carrito.this, "Error al crear seguimiento: " + e.getMessage(), Toast.LENGTH_LONG).show()
                    );
        }
    }

    private void actualizarVista() {
        adapter.notifyDataSetChanged();
        double total = CarritoManager.getInstance().obtenerTotal();
        int totalItems = CarritoManager.getInstance().obtenerCantidadTotalItems();

        tvPrecioTotal.setText(String.format(Locale.US, "$%.0f", total));
        if (tvCantidadTotalItems != null) {
            tvCantidadTotalItems.setText(totalItems == 1 ? "1 servicio" : totalItems + " servicios");
        }

        if (listaCarro.isEmpty()) {
            if (layoutCarroVacio != null) layoutCarroVacio.setVisibility(View.VISIBLE);
            rvProductosCarrito.setVisibility(View.GONE);
            btnConfirmarCompra.setEnabled(false);
            btnConfirmarCompra.setAlpha(0.5f);
            btnVaciarCarro.setVisibility(View.GONE);
            if (tvSubtituloCarrito != null) {
                tvSubtituloCarrito.setText("Sin servicios seleccionados");
            }
        } else {
            if (layoutCarroVacio != null) layoutCarroVacio.setVisibility(View.GONE);
            rvProductosCarrito.setVisibility(View.VISIBLE);
            btnConfirmarCompra.setEnabled(true);
            btnConfirmarCompra.setAlpha(1.0f);
            btnConfirmarCompra.setText(String.format(Locale.US, "Pagar con Webpay ($%.0f)", total));
            btnVaciarCarro.setVisibility(View.VISIBLE);
            if (tvSubtituloCarrito != null) {
                tvSubtituloCarrito.setText(totalItems == 1
                        ? "1 servicio listo para pagar"
                        : totalItems + " servicios listos para pagar");
            }
        }
    }

    private class CarritoAdapter extends RecyclerView.Adapter<CarritoAdapter.CarritoViewHolder> {
        private final List<Producto> items;

        public CarritoAdapter(List<Producto> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public CarritoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_carrito, parent, false);
            return new CarritoViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull CarritoViewHolder holder, int position) {
            Producto p = items.get(position);
            if (p == null) return;

            holder.tvNombre.setText(p.getNombre() != null ? p.getNombre() : "Servicio ALTOM");
            if (holder.tvUnitario != null) {
                holder.tvUnitario.setText(String.format(Locale.US, "Valor unitario: $%.0f", p.getPrecio()));
            }
            holder.tvPrecio.setText(String.format(Locale.US, "Subtotal: $%.0f", p.getSubtotal()));
            if (holder.tvCantidad != null) {
                holder.tvCantidad.setText(String.valueOf(p.getCantidad()));
            }

            String nombre = p.getNombre() != null ? p.getNombre().toLowerCase() : "";
            if (nombre.contains("freno")) {
                holder.ivItem.setImageResource(R.drawable.frenos);
            } else if (nombre.contains("suspens") || nombre.contains("suspensión")) {
                holder.ivItem.setImageResource(R.drawable.suspencion);
            } else if (nombre.contains("general")) {
                holder.ivItem.setImageResource(R.drawable.mantencion_general);
            } else {
                holder.ivItem.setImageResource(R.drawable.mantencion);
            }

            if (holder.btnMas != null) {
                holder.btnMas.setOnClickListener(v -> {
                    int pos = holder.getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        CarritoManager.getInstance().incrementarCantidad(pos);
                        actualizarVista();
                    }
                });
            }

            if (holder.btnMenos != null) {
                holder.btnMenos.setOnClickListener(v -> {
                    int pos = holder.getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        CarritoManager.getInstance().disminuirCantidad(pos);
                        actualizarVista();
                    }
                });
            }

            holder.btnEliminar.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    CarritoManager.getInstance().eliminarProducto(pos);
                    actualizarVista();
                }
            });
        }

        @Override
        public int getItemCount() {
            return items != null ? items.size() : 0;
        }

        class CarritoViewHolder extends RecyclerView.ViewHolder {
            TextView tvNombre, tvUnitario, tvPrecio, tvCantidad, btnMas, btnMenos;
            ImageView ivItem;
            ImageButton btnEliminar;

            public CarritoViewHolder(@NonNull View itemView) {
                super(itemView);
                tvNombre = itemView.findViewById(R.id.tvNombreItemCarro);
                tvUnitario = itemView.findViewById(R.id.tvUnitarioItemCarro);
                tvPrecio = itemView.findViewById(R.id.tvPrecioItemCarro);
                tvCantidad = itemView.findViewById(R.id.tvCantidadItemCarro);
                btnMas = itemView.findViewById(R.id.btnMasItem);
                btnMenos = itemView.findViewById(R.id.btnMenosItem);
                ivItem = itemView.findViewById(R.id.ivItemCarro);
                btnEliminar = itemView.findViewById(R.id.btnEliminarItem);
            }
        }
    }
}