package cl.botanik.seguridad;

import cl.botanik.modelo.Rol;
import cl.botanik.modelo.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Genera y verifica los tokens de acceso (JWT firmados con HMAC-SHA256).
 *
 * Un JWT tiene tres partes separadas por puntos: encabezado, contenido
 * (claims) y firma. El contenido NO esta cifrado, cualquiera puede leerlo; lo
 * que garantiza la firma es que nadie lo modifico. Por eso en el token van
 * solo datos de identificacion (RUN, correo, nombre, rol), nunca la contrasena.
 */
@Service
public class JwtServicio {

    static final String EMISOR = "botanik-api";

    private final SecretKey clave;
    private final Duration vidaAcceso;

    public JwtServicio(PropiedadesJwt propiedades) {
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(propiedades.secreto()));
        this.vidaAcceso = Duration.ofMinutes(propiedades.minutosAcceso());
    }

    /** Emite un token de acceso de vida corta para el usuario. */
    public String generar(Usuario usuario) {
        Instant ahora = Instant.now();

        return Jwts.builder()
                .issuer(EMISOR)
                .subject(usuario.getRun())
                .claim("correo", usuario.getCorreo())
                .claim("nombre", usuario.getNombre())
                .claim("rol", usuario.getRol().name())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(vidaAcceso)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Verifica firma, emisor y vencimiento. Si algo falla lanza JwtException
     * (ExpiredJwtException si solo vencio) y el filtro responde 401.
     */
    public UsuarioAutenticado verificar(String token) throws JwtException {
        Claims datos = Jwts.parser()
                .verifyWith(clave)
                .requireIssuer(EMISOR)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return new UsuarioAutenticado(
                datos.getSubject(),
                datos.get("correo", String.class),
                datos.get("nombre", String.class),
                Rol.valueOf(datos.get("rol", String.class)));
    }

    public long segundosDeVida() {
        return vidaAcceso.toSeconds();
    }
}
