package cl.botanik.modelo;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Tabla PRODUCTO del modelo propuesto.
 *
 * El precio es BigDecimal y no double: el dinero no admite errores de
 * redondeo binario (0.1 + 0.2 != 0.3 en double). Admite decimales y el valor 0
 * representa un producto gratuito.
 */
@Entity
@Table(name = "producto")
public class Producto {

    @Id
    @Column(length = 20)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precio;

    /* Si existe, el producto esta en oferta y se cobra este valor. */
    @Column(name = "precio_oferta", precision = 12, scale = 2)
    private BigDecimal precioOferta;

    @Column(nullable = false)
    private Integer stock;

    @Column(name = "stock_critico")
    private Integer stockCritico;

    @Column(nullable = false)
    private boolean destacado;

    @Column(length = 200)
    private String imagen;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subcategoria_id")
    private Subcategoria subcategoria;

    @ManyToMany
    @JoinTable(name = "producto_etiqueta",
            joinColumns = @JoinColumn(name = "producto_codigo"),
            inverseJoinColumns = @JoinColumn(name = "etiqueta_id"))
    @OrderColumn(name = "posicion")
    private List<Etiqueta> etiquetas = new ArrayList<>();

    /* Galeria del detalle. Es un valor del producto, no una entidad propia. */
    @ElementCollection
    @CollectionTable(name = "producto_imagen", joinColumns = @JoinColumn(name = "producto_codigo"))
    @OrderColumn(name = "posicion")
    @Column(name = "ruta", length = 200)
    private List<String> imagenes = new ArrayList<>();

    protected Producto() {
    }

    public Producto(String codigo) {
        this.codigo = codigo;
    }

    /** Precio que se cobra hoy: el de oferta si existe, si no el normal. */
    public BigDecimal precioVigente() {
        return precioOferta != null ? precioOferta : precio;
    }

    /** Alerta de inventario (R.15): stock igual o menor al stock critico. */
    public boolean enStockCritico() {
        return stockCritico != null && stock <= stockCritico;
    }

    public void descontarStock(int cantidad) {
        this.stock = this.stock - cantidad;
    }

    /** Devuelve al inventario lo de una venta cancelada. */
    public void reponerStock(int cantidad) {
        this.stock = this.stock + cantidad;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public BigDecimal getPrecioOferta() {
        return precioOferta;
    }

    public void setPrecioOferta(BigDecimal precioOferta) {
        this.precioOferta = precioOferta;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Integer getStockCritico() {
        return stockCritico;
    }

    public void setStockCritico(Integer stockCritico) {
        this.stockCritico = stockCritico;
    }

    public boolean isDestacado() {
        return destacado;
    }

    public void setDestacado(boolean destacado) {
        this.destacado = destacado;
    }

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public Subcategoria getSubcategoria() {
        return subcategoria;
    }

    public void setSubcategoria(Subcategoria subcategoria) {
        this.subcategoria = subcategoria;
    }

    public List<Etiqueta> getEtiquetas() {
        return etiquetas;
    }

    public void setEtiquetas(List<Etiqueta> etiquetas) {
        this.etiquetas.clear();
        this.etiquetas.addAll(etiquetas);
    }

    public List<String> getImagenes() {
        return imagenes;
    }

    public void setImagenes(List<String> imagenes) {
        this.imagenes.clear();
        this.imagenes.addAll(imagenes);
    }
}
