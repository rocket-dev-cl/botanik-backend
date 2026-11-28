package cl.botanik.excepcion;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manejo centralizado de errores (@RestControllerAdvice).
 *
 * Los servicios lanzan excepciones con significado de negocio y no saben nada
 * de HTTP. Aca se traduce cada una a su codigo de estado y a una respuesta
 * JSON con la misma forma. Ningun controlador tiene try/catch.
 */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorRespuesta> noEncontrado(RecursoNoEncontradoException e, HttpServletRequest req) {
        return responder(HttpStatus.NOT_FOUND, e.getMessage(), null, req);
    }

    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<ErrorRespuesta> conflicto(ConflictoException e, HttpServletRequest req) {
        Map<String, String> errores = e.getCampo() == null ? null : Map.of(e.getCampo(), e.getMessage());
        return responder(HttpStatus.CONFLICT, e.getMessage(), errores, req);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorRespuesta> reglaNegocio(ReglaNegocioException e, HttpServletRequest req) {
        Map<String, String> errores = e.getCampo() == null ? null : Map.of(e.getCampo(), e.getMessage());
        return responder(HttpStatus.BAD_REQUEST, e.getMessage(), errores, req);
    }

    @ExceptionHandler(NoAutenticadoException.class)
    public ResponseEntity<ErrorRespuesta> noAutenticado(NoAutenticadoException e, HttpServletRequest req) {
        return responder(HttpStatus.UNAUTHORIZED, e.getMessage(), null, req);
    }

    /* Bean Validation: un mensaje por campo, igual que en los formularios del frontend. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorRespuesta> validacion(MethodArgumentNotValidException e, HttpServletRequest req) {
        Map<String, String> errores = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(error -> errores.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return responder(HttpStatus.BAD_REQUEST, "Revisa los datos ingresados.", errores, req);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRespuesta> cuerpoInvalido(HttpMessageNotReadableException e, HttpServletRequest req) {
        return responder(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud no es un JSON valido.", null, req);
    }

    /* @PreAuthorize rechaza dentro del controlador: sin este manejador caeria en el 500. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorRespuesta> accesoDenegado(AccessDeniedException e, HttpServletRequest req) {
        return responder(HttpStatus.FORBIDDEN, "No tienes permisos para esta accion.", null, req);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorRespuesta> rutaInexistente(NoResourceFoundException e, HttpServletRequest req) {
        return responder(HttpStatus.NOT_FOUND, "La ruta no existe.", null, req);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorRespuesta> metodoNoPermitido(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        return responder(HttpStatus.METHOD_NOT_ALLOWED, "Metodo no permitido en esta ruta.", null, req);
    }

    /* Cualquier otra falla: se registra el detalle en el log y al cliente solo se le dice que fallo. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorRespuesta> inesperado(Exception e, HttpServletRequest req) {
        LOG.error("Error no controlado en {}", req.getRequestURI(), e);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrio un error inesperado en el servidor.", null, req);
    }

    private ResponseEntity<ErrorRespuesta> responder(HttpStatus estado, String mensaje,
                                                     Map<String, String> errores, HttpServletRequest req) {
        ErrorRespuesta cuerpo = new ErrorRespuesta(estado.value(), estado.getReasonPhrase(), mensaje,
                errores, req.getRequestURI(), Instant.now());
        return ResponseEntity.status(estado).body(cuerpo);
    }
}
