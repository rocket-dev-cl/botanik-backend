package cl.botanik.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Optional;

/**
 * Cupones de descuento vigentes. Son los mismos que muestra el carrito del
 * frontend, pero el que calcula el descuento que se cobra es el servidor: el
 * navegador puede ser manipulado, la API no.
 */
public enum Cupon {
    BOTANIK10("10% de descuento", Tipo.PORCENTAJE, 10, 0),
    VERDE5000("$5.000 de descuento", Tipo.MONTO, 5000, 20000),
    BIENVENIDA("15% de descuento", Tipo.PORCENTAJE, 15, 0);

    public enum Tipo { PORCENTAJE, MONTO }

    private final String descripcion;
    private final Tipo tipo;
    private final BigDecimal valor;
    private final BigDecimal minimo;

    Cupon(String descripcion, Tipo tipo, int valor, int minimo) {
        this.descripcion = descripcion;
        this.tipo = tipo;
        this.valor = BigDecimal.valueOf(valor);
        this.minimo = BigDecimal.valueOf(minimo);
    }

    public static Optional<Cupon> buscar(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return Optional.empty();
        }
        String limpio = codigo.trim().toUpperCase();
        return Arrays.stream(values()).filter(cupon -> cupon.name().equals(limpio)).findFirst();
    }

    /**
     * Descuento sobre un subtotal. Bajo el minimo de compra no descuenta nada,
     * y un descuento de monto nunca supera el subtotal (el total no queda negativo).
     */
    public BigDecimal calcularDescuento(BigDecimal subtotal) {
        if (subtotal.compareTo(minimo) < 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        if (tipo == Tipo.PORCENTAJE) {
            // Se redondea al peso: no existen los centavos en una boleta chilena.
            return subtotal.multiply(valor).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP).setScale(2);
        }
        return valor.min(subtotal).setScale(2, RoundingMode.HALF_UP);
    }

    public String getDescripcion() {
        return descripcion;
    }
}
