package cl.botanik.controlador;

import cl.botanik.dto.RegionDto;
import cl.botanik.servicio.RegionServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/regiones")
@Tag(name = "Regiones", description = "Regiones y comunas de Chile (CUT de la Subdere)")
public class RegionControlador {

    private final RegionServicio servicio;

    public RegionControlador(RegionServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Listar regiones con sus comunas", description = "Publico. De norte a sur.")
    @ApiResponse(responseCode = "200", description = "16 regiones y sus comunas")
    public List<RegionDto> listar() {
        return servicio.listar();
    }
}
