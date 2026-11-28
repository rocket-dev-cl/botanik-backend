package cl.botanik.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Datos para crear o actualizar un producto. Las reglas y los mensajes son los
 * mismos de validaciones.js: el frontend los muestra junto a cada campo.
 *
 * El codigo solo se usa al crear; al actualizar manda el de la URL.
 */
public record ProductoSolicitud(
        @Size(min = 3, max = 20, message = "El codigo debe tener entre 3 y 20 caracteres.")
        String codigo,

        @NotBlank(message = "Ingresa el nombre del producto.")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
        String nombre,

        @Size(max = 500, message = "La descripcion no puede superar los 500 caracteres.")
        String descripcion,

        @NotNull(message = "Ingresa el precio.")
        @DecimalMin(value = "0", message = "El precio no puede ser negativo. Usa 0 para un producto gratuito.")
        BigDecimal precio,

        @DecimalMin(value = "0", message = "El precio de oferta no puede ser negativo.")
        BigDecimal precioOferta,

        @NotNull(message = "Ingresa el stock.")
        @Min(value = 0, message = "El stock no puede ser negativo.")
        Integer stock,

        @Min(value = 0, message = "El stock critico no puede ser negativo.")
        Integer stockCritico,

        @NotBlank(message = "Selecciona una categoria.")
        String categoria,

        @NotBlank(message = "Selecciona una subcategoria.")
        String subcategoria,

        List<String> etiquetas,

        Boolean destacado,

        @Size(max = 200, message = "La ruta de la imagen no puede superar los 200 caracteres.")
        String imagen,

        List<String> imagenes) {
}
