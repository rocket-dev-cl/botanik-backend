package cl.botanik.validacion;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas unitarias del RUN: las mismas reglas que validaciones.js. */
class ValidadorRunTest {

    @ParameterizedTest(name = "{0} es valido")
    @ValueSource(strings = {"123456785", "16789013K", "212345660", "98765433", "190110222", "16789013k"})
    @DisplayName("acepta RUN con digito verificador correcto, incluidos K y 0")
    void aceptaRunValidos(String run) {
        assertTrue(ValidadorRun.esValido(run));
    }

    @Test
    @DisplayName("rechaza el ejemplo del Anexo: el DV de 19011022 es 2, no K")
    void rechazaDigitoIncorrecto() {
        assertEquals("El RUN no es valido: el digito verificador no corresponde.", ValidadorRun.validar("19011022K"));
    }

    @Test
    @DisplayName("rechaza puntos, guion, largo fuera de rango y letras")
    void rechazaFormatoInvalido() {
        assertFalse(ValidadorRun.esValido("12.345.678-5"));
        assertFalse(ValidadorRun.esValido("12345"));
        assertFalse(ValidadorRun.esValido("1234567890"));
        assertFalse(ValidadorRun.esValido("12345A785"));
        assertFalse(ValidadorRun.esValido(""));
    }

    @Test
    @DisplayName("calcula el digito verificador con modulo 11")
    void calculaDigito() {
        assertEquals("5", ValidadorRun.digitoVerificador("12345678"));
        assertEquals("K", ValidadorRun.digitoVerificador("16789013"));
        assertEquals("0", ValidadorRun.digitoVerificador("21234566"));
    }
}
