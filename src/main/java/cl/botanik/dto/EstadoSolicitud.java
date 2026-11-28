package cl.botanik.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record EstadoSolicitud(
        @NotBlank(message = "Selecciona un estado.")
        @Pattern(regexp = "pendiente|preparacion|despachada|entregada|cancelada", message = "El estado no es valido.")
        String estado) {
}
