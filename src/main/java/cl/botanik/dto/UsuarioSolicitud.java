package cl.botanik.dto;

import cl.botanik.validacion.CorreoPermitido;
import cl.botanik.validacion.RunValido;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Datos de un usuario: sirve para el registro publico, para el mantenedor del
 * administrador y para que cada usuario edite su perfil.
 *
 * Lo que cambia entre esos casos (RUN y contrasena obligatorios al crear,
 * perfil forzado a cliente en el registro) lo decide el servicio.
 */
public record UsuarioSolicitud(
        @RunValido
        String run,

        @NotBlank(message = "Ingresa tu nombre.")
        @Size(max = 50, message = "El nombre no puede superar los 50 caracteres.")
        String nombre,

        @NotBlank(message = "Ingresa tus apellidos.")
        @Size(max = 100, message = "Los apellidos no pueden superar los 100 caracteres.")
        String apellidos,

        @NotBlank(message = "Ingresa tu correo electronico.")
        @Size(max = 100, message = "El correo no puede superar los 100 caracteres.")
        @CorreoPermitido
        String correo,

        @Size(min = 4, max = 10, message = "La contrasena debe tener entre 4 y 10 caracteres.")
        String contrasena,

        @PastOrPresent(message = "La fecha de nacimiento no puede estar en el futuro.")
        LocalDate fechaNacimiento,

        @Pattern(regexp = "administrador|vendedor|cliente", message = "Selecciona un perfil valido.")
        String tipo,

        String region,

        @NotBlank(message = "Selecciona una comuna.")
        String comuna,

        @NotBlank(message = "Ingresa tu direccion.")
        @Size(max = 300, message = "La direccion no puede superar los 300 caracteres.")
        String direccion,

        @Pattern(regexp = "^$|^\\+?[0-9\\s]{8,15}$", message = "El telefono solo admite numeros, entre 8 y 15 digitos.")
        String telefono) {
}
