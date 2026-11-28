package cl.botanik.seguridad;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Respuestas de Spring Security cuando rechaza una solicitud, con la misma
 * forma JSON que el resto de los errores de la API.
 *
 * 401 Unauthorized: no se sabe quien eres (sin token, token vencido o falso).
 * 403 Forbidden:    se sabe quien eres, pero tu rol no permite la accion.
 *
 * La distincion le sirve al frontend: ante un 401 intenta renovar el token;
 * ante un 403 no tiene sentido reintentar.
 */
@Component
public class RespuestasSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

    static final String ATRIBUTO_ERROR = "botanik.errorToken";

    @Override
    public void commence(HttpServletRequest req, HttpServletResponse res, AuthenticationException e) throws IOException {
        Object detalle = req.getAttribute(ATRIBUTO_ERROR);
        String mensaje = detalle != null ? detalle.toString() : "Debes iniciar sesion para acceder a este recurso.";
        escribir(res, HttpStatus.UNAUTHORIZED, mensaje, req.getRequestURI());
    }

    @Override
    public void handle(HttpServletRequest req, HttpServletResponse res, AccessDeniedException e) throws IOException {
        escribir(res, HttpStatus.FORBIDDEN, "No tienes permisos para esta accion.", req.getRequestURI());
    }

    void escribir(HttpServletResponse res, HttpStatus estado, String mensaje, String ruta) throws IOException {
        res.setStatus(estado.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.getWriter().write("{\"estado\":" + estado.value()
                + ",\"error\":\"" + estado.getReasonPhrase()
                + "\",\"mensaje\":\"" + mensaje.replace("\"", "'")
                + "\",\"ruta\":\"" + ruta
                + "\",\"fecha\":\"" + Instant.now() + "\"}");
    }
}
