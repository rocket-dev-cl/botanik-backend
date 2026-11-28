package cl.botanik.dto;

import cl.botanik.validacion.CorreoPermitido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Compra que envia el checkout.
 *
 * Las lineas traen solo codigo y cantidad, nunca el precio: el precio lo pone
 * el servidor desde la base. Si el navegador mandara el precio, cualquiera
 * podria comprar a $1 editando la solicitud.
 */
public record BoletaSolicitud(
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

        String region,

        @NotBlank(message = "Selecciona una comuna.")
        String comuna,

        @NotBlank(message = "Ingresa tu direccion.")
        @Size(max = 300, message = "La direccion no puede superar los 300 caracteres.")
        String direccion,

        @Size(max = 300, message = "Las indicaciones no pueden superar los 300 caracteres.")
        String indicaciones,

        String cupon,

        @NotEmpty(message = "El carrito esta vacio.")
        List<@Valid Linea> lineas) {

    public record Linea(
            @NotBlank(message = "Falta el codigo del producto.")
            String codigo,

            @NotNull(message = "Falta la cantidad.")
            @Min(value = 1, message = "La cantidad minima es 1.")
            @Max(value = 99, message = "La cantidad maxima por producto es 99.")
            Integer cantidad) {
    }
}
