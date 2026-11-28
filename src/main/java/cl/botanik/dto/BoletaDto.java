package cl.botanik.dto;

import cl.botanik.modelo.Boleta;
import cl.botanik.modelo.DetalleBoleta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Boleta con su detalle. Conserva la forma de las ordenes del frontend
 * (src/data/ordenes.js): numero, cliente*, region, comuna, lineas...
 */
public record BoletaDto(
        String numero,
        LocalDate fecha,
        String clienteRun,
        String clienteNombre,
        String clienteCorreo,
        String region,
        String comuna,
        String direccion,
        String indicaciones,
        String estado,
        String cupon,
        BigDecimal subtotal,
        BigDecimal descuento,
        BigDecimal total,
        List<LineaDto> lineas) {

    public record LineaDto(String codigo, String nombre, BigDecimal precio, Integer cantidad) {

        static LineaDto desde(DetalleBoleta d) {
            return new LineaDto(d.getCodigoProducto(), d.getNombre(), d.getPrecioUnitario(), d.getCantidad());
        }
    }

    public static BoletaDto desde(Boleta b) {
        return new BoletaDto(
                b.getNumero(),
                b.getFecha(),
                b.getUsuario() != null ? b.getUsuario().getRun() : null,
                b.getClienteNombre(),
                b.getClienteCorreo(),
                b.getComuna().getRegion().getId(),
                b.getComuna().getId(),
                b.getDireccion(),
                b.getIndicaciones(),
                b.getEstado().clave(),
                b.getCupon(),
                b.getSubtotal(),
                b.getDescuento(),
                b.getTotal(),
                b.getDetalles().stream().map(LineaDto::desde).toList());
    }
}
