package cl.botanik.servicio;

import cl.botanik.dto.RegionDto;
import cl.botanik.excepcion.ReglaNegocioException;
import cl.botanik.modelo.Comuna;
import cl.botanik.repositorio.ComunaRepositorio;
import cl.botanik.repositorio.RegionRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class RegionServicio {

    private final RegionRepositorio regiones;
    private final ComunaRepositorio comunas;

    public RegionServicio(RegionRepositorio regiones, ComunaRepositorio comunas) {
        this.regiones = regiones;
        this.comunas = comunas;
    }

    public List<RegionDto> listar() {
        return regiones.findAllByOrderByOrdenAsc().stream().map(RegionDto::desde).toList();
    }

    /**
     * Busca la comuna y, si tambien se indico la region, comprueba que la
     * comuna pertenezca a ella. Lo usan el registro de usuarios y el checkout.
     */
    public Comuna comunaValida(String idComuna, String idRegion) {
        Comuna comuna = comunas.findById(idComuna)
                .orElseThrow(() -> new ReglaNegocioException("comuna", "La comuna seleccionada no existe."));

        if (idRegion != null && !idRegion.isBlank() && !comuna.getRegion().getId().equals(idRegion)) {
            throw new ReglaNegocioException("comuna", "La comuna no pertenece a la region seleccionada.");
        }
        return comuna;
    }
}
