package cl.botanik.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginSolicitud(
        @NotBlank(message = "Ingresa tu correo electronico.")
        @Size(max = 100, message = "El correo no puede superar los 100 caracteres.")
        String correo,

        @NotBlank(message = "Ingresa tu contrasena.")
        @Size(min = 4, max = 10, message = "La contrasena debe tener entre 4 y 10 caracteres.")
        String contrasena) {
}
