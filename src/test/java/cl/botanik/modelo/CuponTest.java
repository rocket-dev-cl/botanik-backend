package cl.botanik.modelo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CuponTest {

    private static BigDecimal pesos(int valor) {
        return BigDecimal.valueOf(valor).setScale(2);
    }

    @Test
    @DisplayName("el cupon de porcentaje descuenta y redondea al peso")
    void porcentaje() {
        assertEquals(pesos(6597), Cupon.BOTANIK10.calcularDescuento(pesos(65970)));
        assertEquals(pesos(7194), Cupon.BIENVENIDA.calcularDescuento(pesos(47960)));
    }

    @Test
    @DisplayName("el cupon de monto exige un minimo de compra")
    void montoConMinimo() {
        assertEquals(pesos(5000), Cupon.VERDE5000.calcularDescuento(pesos(35000)));
        assertEquals(pesos(0), Cupon.VERDE5000.calcularDescuento(pesos(10000)));
    }

    @Test
    @DisplayName("se busca sin importar mayusculas ni espacios")
    void busqueda() {
        assertEquals(Cupon.BOTANIK10, Cupon.buscar("  botanik10 ").orElseThrow());
        assertTrue(Cupon.buscar("NOEXISTE").isEmpty());
        assertTrue(Cupon.buscar(null).isEmpty());
    }
}
