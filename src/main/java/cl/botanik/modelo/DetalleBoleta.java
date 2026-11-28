package cl.botanik.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Tabla DETALLE_BOLETA del modelo propuesto: una linea por producto vendido.
 *
 * La linea CONGELA codigo, nombre y precio del momento de la venta. Una boleta
 * es un registro historico: si despues el administrador cambia el precio o
 * elimina el producto, la boleta tiene que seguir mostrando lo que se cobro.
 *
 * La referencia al producto se mantiene para la relacion del modelo, pero es
 * opcional: al eliminar un producto se suelta (queda null) y los datos
 * congelados conservan la historia.
 */
@Entity
@Table(name = "detalle_boleta")
public class DetalleBoleta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "boleta_id")
    private Boleta boleta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_codigo")
    private Producto producto;

    @Column(name = "codigo_producto", nullable = false, length = 20)
    private String codigoProducto;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(name = "precio_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    @Column(nullable = false)
    private Integer cantidad;

    protected DetalleBoleta() {
    }

    public DetalleBoleta(Producto producto, String codigoProducto, String nombre,
                         BigDecimal precioUnitario, Integer cantidad) {
        this.producto = producto;
        this.codigoProducto = codigoProducto;
        this.nombre = nombre;
        this.precioUnitario = precioUnitario;
        this.cantidad = cantidad;
    }

    public BigDecimal subtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }

    /** Al eliminar el producto, la linea conserva sus datos congelados. */
    public void soltarProducto() {
        this.producto = null;
    }

    public Long getId() {
        return id;
    }

    public Boleta getBoleta() {
        return boleta;
    }

    void setBoleta(Boleta boleta) {
        this.boleta = boleta;
    }

    public Producto getProducto() {
        return producto;
    }

    public String getCodigoProducto() {
        return codigoProducto;
    }

    public String getNombre() {
        return nombre;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public Integer getCantidad() {
        return cantidad;
    }
}
