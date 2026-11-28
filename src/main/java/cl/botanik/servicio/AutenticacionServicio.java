package cl.botanik.servicio;

import cl.botanik.dto.SesionDto;
import cl.botanik.dto.UsuarioDto;
import cl.botanik.dto.UsuarioSolicitud;
import cl.botanik.excepcion.NoAutenticadoException;
import cl.botanik.modelo.TokenRenovacion;
import cl.botanik.modelo.Usuario;
import cl.botanik.repositorio.TokenRenovacionRepositorio;
import cl.botanik.repositorio.UsuarioRepositorio;
import cl.botanik.seguridad.JwtServicio;
import cl.botanik.seguridad.PropiedadesJwt;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Inicio de sesion, renovacion y cierre.
 *
 * Se trabaja con dos tokens:
 *
 *   Token de acceso (JWT, 15 min). Viaja en la cabecera Authorization de cada
 *   solicitud. El servidor no lo guarda: lo valida con la firma. Como no se
 *   puede revocar, dura poco.
 *
 *   Token de renovacion (aleatorio, 7 dias). Viaja solo en una cookie httpOnly
 *   hacia /api/v1/auth. Se guarda (su hash) en la base y SI se puede revocar.
 *   Sirve unicamente para pedir un token de acceso nuevo.
 *
 * Rotacion: cada renovacion invalida el token de renovacion usado y entrega uno
 * nuevo. Si alguien presenta uno ya usado, significa que fue copiado: se
 * revocan todas las sesiones del usuario por seguridad.
 */
@Service
@Transactional
public class AutenticacionServicio {

    /** Resultado interno: la sesion para el cuerpo y el token para la cookie. */
    public record SesionEmitida(SesionDto sesion, String tokenRenovacion, Duration vidaRenovacion) {
    }

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final AuthenticationManager gestor;
    private final UsuarioRepositorio usuarios;
    private final TokenRenovacionRepositorio tokens;
    private final JwtServicio jwt;
    private final UsuarioServicio usuarioServicio;
    private final Duration vidaRenovacion;
    private final Duration margenConcurrencia;

    public AutenticacionServicio(AuthenticationManager gestor, UsuarioRepositorio usuarios,
                                 TokenRenovacionRepositorio tokens, JwtServicio jwt,
                                 UsuarioServicio usuarioServicio, PropiedadesJwt propiedades) {
        this.gestor = gestor;
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.jwt = jwt;
        this.usuarioServicio = usuarioServicio;
        this.vidaRenovacion = Duration.ofDays(propiedades.diasRenovacion());
        this.margenConcurrencia = Duration.ofSeconds(propiedades.segundosGracia());
    }

    /**
     * Verifica las credenciales con el AuthenticationManager de Spring Security.
     * El mensaje de error es el mismo si el correo no existe o si la contrasena
     * es incorrecta: asi no se puede averiguar que correos estan registrados.
     */
    public SesionEmitida iniciarSesion(String correo, String contrasena) {
        try {
            gestor.authenticate(new UsernamePasswordAuthenticationToken(correo.trim(), contrasena));
        } catch (AuthenticationException e) {
            throw new NoAutenticadoException("Correo o contrasena incorrectos.");
        }

        Usuario usuario = usuarios.findByCorreoIgnoreCase(correo.trim())
                .orElseThrow(() -> new NoAutenticadoException("Correo o contrasena incorrectos."));
        return emitir(usuario);
    }

    /** Registro de un cliente nuevo, que queda con la sesion iniciada. */
    public SesionEmitida registrar(UsuarioSolicitud solicitud) {
        return emitir(usuarioServicio.registrar(solicitud));
    }

    /*
     * noRollbackFor: si se detecta la reutilizacion de un token, la revocacion de
     * todas las sesiones tiene que quedar guardada aunque la respuesta sea un 401.
     * Sin esto, la excepcion desharia la transaccion y con ella la revocacion.
     */
    @Transactional(noRollbackFor = NoAutenticadoException.class)
    public SesionEmitida renovar(String tokenRenovacion) {
        if (tokenRenovacion == null || tokenRenovacion.isBlank()) {
            throw new NoAutenticadoException("No hay una sesion para renovar.");
        }

        TokenRenovacion guardado = tokens.findByHashToken(hash(tokenRenovacion))
                .orElseThrow(() -> new NoAutenticadoException("La sesion no es valida. Inicia sesion nuevamente."));

        if (guardado.isRevocado()) {
            // Dos pestanas renovando a la vez: la segunda llega con el token recien rotado.
            // Se rechaza, pero sin cerrar las demas sesiones; el navegador ya tiene la cookie nueva.
            if (guardado.rotadoHaceMenosDe(margenConcurrencia, Instant.now())) {
                throw new NoAutenticadoException("La sesion se renovo en otra pestana. Intenta nuevamente.");
            }
            // Reutilizacion de un token viejo: posible robo. Se cierran todas las sesiones.
            tokens.revocarTodos(guardado.getUsuario().getRun(), Instant.now());
            throw new NoAutenticadoException("La sesion fue cerrada por seguridad. Inicia sesion nuevamente.");
        }
        if (!guardado.vigente(Instant.now())) {
            throw new NoAutenticadoException("La sesion expiro. Inicia sesion nuevamente.");
        }

        guardado.revocar();
        return emitir(guardado.getUsuario());
    }

    public void cerrarSesion(String tokenRenovacion) {
        if (tokenRenovacion == null || tokenRenovacion.isBlank()) {
            return;
        }
        tokens.findByHashToken(hash(tokenRenovacion)).ifPresent(TokenRenovacion::revocar);
    }

    @Transactional(readOnly = true)
    public UsuarioDto usuarioActual(String run) {
        return usuarioServicio.obtener(run);
    }

    private SesionEmitida emitir(Usuario usuario) {
        String tokenAcceso = jwt.generar(usuario);
        String tokenRenovacion = generarAleatorio();
        Instant ahora = Instant.now();

        tokens.save(new TokenRenovacion(hash(tokenRenovacion), usuario, ahora, ahora.plus(vidaRenovacion)));

        SesionDto sesion = new SesionDto(tokenAcceso, "Bearer", jwt.segundosDeVida(), UsuarioDto.desde(usuario));
        return new SesionEmitida(sesion, tokenRenovacion, vidaRenovacion);
    }

    /** 256 bits aleatorios: imposible de adivinar. */
    private static String generarAleatorio() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String valor) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
