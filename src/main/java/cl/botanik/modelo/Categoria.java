package cl.botanik.modelo;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * Tabla CATEGORIA del modelo propuesto.
 * El identificador es legible ("plantas") porque el frontend lo usa en las
 * rutas y en los filtros; un numero correlativo obligaria a traducirlo.
 */
@Entity
@Table(name = "categoria")
public class Categoria {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, length = 60)
    private String nombre;

    /* Orden en el menu de la tienda: Plantas primero, Herramientas al final. */
    @Column(nullable = false)
    private Integer orden;

    /* La subcategoria no existe sin su categoria: se guarda y se borra con ella. */
    @OneToMany(mappedBy = "categoria", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<Subcategoria> subcategorias = new ArrayList<>();

    protected Categoria() {
    }

    public Categoria(String id, String nombre, Integer orden) {
        this.id = id;
        this.nombre = nombre;
        this.orden = orden;
    }

    public void agregarSubcategoria(String clave, String nombre) {
        subcategorias.add(new Subcategoria(clave, nombre, this));
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Integer getOrden() {
        return orden;
    }

    public List<Subcategoria> getSubcategorias() {
        return subcategorias;
    }
}
