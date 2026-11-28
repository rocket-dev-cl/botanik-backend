package cl.botanik.dto;

import cl.botanik.modelo.Etiqueta;

public record EtiquetaDto(String id, String nombre, String categoria, String eje) {

    public static EtiquetaDto desde(Etiqueta e) {
        return new EtiquetaDto(e.getId(), e.getNombre(), e.getCategoria().getId(), e.getEje());
    }
}
