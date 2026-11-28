package cl.botanik.dto;

import cl.botanik.modelo.Usuario;

import java.time.LocalDate;

/**
 * Usuario hacia el frontend. Nunca incluye la contrasena, ni siquiera el hash.
 * "tipo" conserva el nombre que ya usaba el frontend para el perfil.
 */
public record UsuarioDto(
        String run,
        String nombre,
        String apellidos,
        String correo,
        LocalDate fechaNacimiento,
        String tipo,
        String region,
        String comuna,
        String direccion,
        String telefono) {

    public static UsuarioDto desde(Usuario u) {
        return new UsuarioDto(
                u.getRun(),
                u.getNombre(),
                u.getApellidos(),
                u.getCorreo(),
                u.getFechaNacimiento(),
                u.getRol().clave(),
                u.getComuna() != null ? u.getComuna().getRegion().getId() : null,
                u.getComuna() != null ? u.getComuna().getId() : null,
                u.getDireccion(),
                u.getTelefono());
    }
}
