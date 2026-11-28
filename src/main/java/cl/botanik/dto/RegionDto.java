package cl.botanik.dto;

import cl.botanik.modelo.Region;

import java.util.List;

/** Region con sus comunas, para los selects dependientes del frontend. */
public record RegionDto(String id, String nombre, List<ComunaDto> comunas) {

    public record ComunaDto(String id, String nombre) {
    }

    public static RegionDto desde(Region r) {
        return new RegionDto(r.getId(), r.getNombre(),
                r.getComunas().stream().map(c -> new ComunaDto(c.getId(), c.getNombre())).toList());
    }
}
