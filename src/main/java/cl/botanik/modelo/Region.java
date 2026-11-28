package cl.botanik.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * Region de Chile. El id son los dos digitos del Codigo Unico Territorial
 * (CUT) de la Subdere: verificable contra una fuente oficial. Es texto porque
 * "05" como numero perderia el cero.
 */
@Entity
@Table(name = "region")
public class Region {

    @Id
    @Column(length = 2)
    private String id;

    @Column(nullable = false, length = 80)
    private String nombre;

    /* De norte a sur, que es como se espera ver una region en un select. */
    @Column(nullable = false)
    private Integer orden;

    @OneToMany(mappedBy = "region")
    @OrderBy("orden")
    private List<Comuna> comunas = new ArrayList<>();

    protected Region() {
    }

    public Region(String id, String nombre, Integer orden) {
        this.id = id;
        this.nombre = nombre;
        this.orden = orden;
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

    public List<Comuna> getComunas() {
        return comunas;
    }
}
