package cl.botanik.seguridad;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parametros de los tokens, leidos de application.properties (botanik.jwt.*).
 *
 * @param secreto         clave HMAC en Base64, de al menos 256 bits
 * @param minutosAcceso   vida del token de acceso
 * @param diasRenovacion  vida del token de renovacion
 * @param cookieSegura    true para que la cookie viaje solo por HTTPS
 * @param segundosGracia  margen en que un token recien rotado no se considera robado
 */
@ConfigurationProperties(prefix = "botanik.jwt")
public record PropiedadesJwt(String secreto, long minutosAcceso, long diasRenovacion, boolean cookieSegura,
                             long segundosGracia) {
}
