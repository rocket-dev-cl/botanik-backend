package cl.botanik.excepcion;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/**
 * Forma unica de todos los errores de la API. El frontend siempre lee
 * "mensaje" para el aviso general y "errores" para marcar campos.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorRespuesta(
        int estado,
        String error,
        String mensaje,
        Map<String, String> errores,
        String ruta,
        Instant fecha) {
}
