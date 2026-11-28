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
import jakarta.persistence.UniqueConstraint;

/**
 * Subcategoria: responde "que es o donde va" el producto. Es excluyente.
 *
 * La clave ("interior") se repite entre categorias: hay maceteros de interior
 * y plantas de interior. Por eso la clave sola no sirve de llave primaria y la
 * unicidad se exige sobre el par (categoria, clave).
 */
@Entity
@Table(name = "subcategoria",
        uniqueConstraints = @UniqueConstraint(columnNames = {"categoria_id", "clave"}))
public class Subcategoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String clave;

    @Column(nullable = false, length = 60)
    private String nombre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    protected Subcategoria() {
    }

    public Subcategoria(String clave, String nombre, Categoria categoria) {
        this.clave = clave;
        this.nombre = nombre;
        this.categoria = categoria;
    }

    public Long getId() {
        return id;
    }

    public String getClave() {
        return clave;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Categoria getCategoria() {
        return categoria;
    }
}
