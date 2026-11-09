package cl.ipvg.proyectoaltom;

import java.util.ArrayList;
import java.util.List;

public class CarritoManager {

    private static CarritoManager instance;
    private final List<Producto> productosEnCarro;
    private final List<Producto> historialPedidos;

    private CarritoManager() {
        productosEnCarro = new ArrayList<>();
        historialPedidos = new ArrayList<>();
    }

    public static synchronized CarritoManager getInstance() {
        if (instance == null) {
            instance = new CarritoManager();
        }
        return instance;
    }

    public void agregarProducto(Producto producto) {
        if (producto == null) return;

        for (Producto existente : productosEnCarro) {
            if (mismoProducto(existente, producto)) {
                existente.setCantidad(existente.getCantidad() + 1);
                sincronizarListasEstaticas();
                return;
            }
        }

        Producto nuevo = producto.copiar();
        nuevo.setCantidad(1);
        productosEnCarro.add(nuevo);
        sincronizarListasEstaticas();
    }

    private boolean mismoProducto(Producto a, Producto b) {
        if (a == null || b == null) return false;
        if (a.getId() != null && b.getId() != null && !a.getId().isEmpty()) {
            return a.getId().equals(b.getId());
        }
        if (a.getNombre() != null && b.getNombre() != null) {
            return a.getNombre().equalsIgnoreCase(b.getNombre());
        }
        return false;
    }

    public void incrementarCantidad(int index) {
        if (index >= 0 && index < productosEnCarro.size()) {
            Producto p = productosEnCarro.get(index);
            p.setCantidad(p.getCantidad() + 1);
            sincronizarListasEstaticas();
        }
    }

    public void disminuirCantidad(int index) {
        if (index >= 0 && index < productosEnCarro.size()) {
            Producto p = productosEnCarro.get(index);
            if (p.getCantidad() > 1) {
                p.setCantidad(p.getCantidad() - 1);
            } else {
                productosEnCarro.remove(index);
            }
            sincronizarListasEstaticas();
        }
    }

    public void eliminarProducto(int index) {
        if (index >= 0 && index < productosEnCarro.size()) {
            productosEnCarro.remove(index);
            sincronizarListasEstaticas();
        }
    }

    public List<Producto> getProductos() {
        return productosEnCarro;
    }

    public List<Producto> getHistorialPedidos() {
        return historialPedidos;
    }

    public void restaurarProductos(List<Producto> respaldo) {
        productosEnCarro.clear();
        if (respaldo != null) {
            productosEnCarro.addAll(respaldo);
        }
        sincronizarListasEstaticas();
    }

    public void vaciarCarrito() {
        productosEnCarro.clear();
        sincronizarListasEstaticas();
    }

    public void registrarCompraEnHistorial() {
        for (Producto p : productosEnCarro) {
            historialPedidos.add(p.copiar());
        }
        productosEnCarro.clear();
        sincronizarListasEstaticas();
    }

    public int obtenerCantidadTotalItems() {
        int totalItems = 0;
        for (Producto p : productosEnCarro) {
            if (p != null) {
                totalItems += p.getCantidad();
            }
        }
        return totalItems;
    }

    public double obtenerTotal() {
        double total = 0.0;
        for (Producto p : productosEnCarro) {
            if (p != null) {
                total += p.getSubtotal();
            }
        }
        return total;
    }

    private void sincronizarListasEstaticas() {
        Carrito.productosSeleccionados.clear();
        Carrito.productosSeleccionados.addAll(productosEnCarro);
        Carrito.historialPedidos.clear();
        Carrito.historialPedidos.addAll(historialPedidos);
    }
}