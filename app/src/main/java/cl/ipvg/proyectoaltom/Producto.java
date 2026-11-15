package cl.ipvg.proyectoaltom;

public class Producto {
    private String id;
    private String nombre;
    private String categoria;
    private double precio;
    private int stock;
    private String descripcion;
    private int cantidad = 1;
    private boolean activo = true;
    private String imagenUrl = "";

    public Producto() {}

    public Producto(String nombre, String categoria, double precio, int stock, String descripcion) {
        this.nombre = nombre;
        this.categoria = categoria;
        this.precio = precio;
        this.stock = stock;
        this.descripcion = descripcion;
        this.cantidad = 1;
        this.activo = true;
        this.imagenUrl = "";
    }

    public Producto copiar() {
        Producto copia = new Producto(this.nombre, this.categoria, this.precio, this.stock, this.descripcion);
        copia.setId(this.id);
        copia.setCantidad(this.cantidad > 0 ? this.cantidad : 1);
        copia.setActivo(this.activo);
        copia.setImagenUrl(this.imagenUrl);
        return copia;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }

    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public int getCantidad() { return cantidad > 0 ? cantidad : 1; }
    public void setCantidad(int cantidad) { this.cantidad = Math.max(1, cantidad); }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public String getImagenUrl() { return imagenUrl; }
    public void setImagenUrl(String imagenUrl) { this.imagenUrl = imagenUrl; }

    public double getSubtotal() {
        return precio * getCantidad();
    }
}