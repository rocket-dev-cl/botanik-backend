package cl.botanik.dto;

import cl.botanik.modelo.EstadoBoleta;

public record EstadoDto(String id, String nombre) {

    public static EstadoDto desde(EstadoBoleta e) {
        return new EstadoDto(e.clave(), e.getNombre());
    }
}
