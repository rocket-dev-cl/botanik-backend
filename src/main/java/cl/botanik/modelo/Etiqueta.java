package cl.botanik.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Etiqueta: responde "como es" el producto. Es multiple y alimenta los filtros.
 * Es un listado cerrado: se administra en la base, no se inventa al cargar un
 * producto.
 */
@Entity
@Table(name = "etiqueta")
public class Etiqueta {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, length = 60)
    private String nombre;

    /* Eje de clasificacion: tipo, uso, cuidado, material... */
    @Column(nullable = false, length = 30)
    private String eje;

    /* Posicion en los filtros: agrupa las etiquetas por eje. */
    @Column(nullable = false)
    private Integer orden;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    protected Etiqueta() {
    }

    public Etiqueta(String id, String nombre, String eje, Integer orden, Categoria categoria) {
        this.id = id;
        this.nombre = nombre;
        this.eje = eje;
        this.orden = orden;
        this.categoria = categoria;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getEje() {
        return eje;
    }

    public Integer getOrden() {
        return orden;
    }

    public Categoria getCategoria() {
        return categoria;
    }
}
