package cl.botanik.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Comuna de Chile. El id son los cinco digitos del CUT; sus dos primeros son
 * la region a la que pertenece.
 */
@Entity
@Table(name = "comuna")
public class Comuna {

    @Id
    @Column(length = 5)
    private String id;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false)
    private Integer orden;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "region_id")
    private Region region;

    protected Comuna() {
    }

    public Comuna(String id, String nombre, Integer orden, Region region) {
        this.id = id;
        this.nombre = nombre;
        this.orden = orden;
        this.region = region;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Integer getOrden() {
        return orden;
    }

    public Region getRegion() {
        return region;
    }
}
