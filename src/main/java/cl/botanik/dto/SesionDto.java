package cl.botanik.dto;

/**
 * Respuesta del login y de la renovacion.
 *
 * En el cuerpo solo viaja el token de acceso, que dura minutos. El token de
 * renovacion va en una cookie httpOnly que JavaScript no puede leer.
 */
public record SesionDto(String tokenAcceso, String tipoToken, long expiraEnSegundos, UsuarioDto usuario) {
}
