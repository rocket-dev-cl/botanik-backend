package cl.botanik.validacion;

/**
 * Reglas del RUN chileno, identicas a las de validaciones.js del frontend:
 * sin puntos ni guion, entre 7 y 9 caracteres y con digito verificador
 * correcto segun modulo 11.
 *
 * Se repiten en el servidor porque la validacion del navegador es solo una
 * ayuda para el usuario: cualquiera puede saltarsela llamando a la API.
 */
public final class ValidadorRun {

    private ValidadorRun() {
    }

    /** Modulo 11 sobre el cuerpo del RUN. El resultado puede ser un digito o K. */
    public static String digitoVerificador(String cuerpo) {
        int suma = 0;
        int multiplicador = 2;

        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplicador;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }

        int resto = 11 - (suma % 11);

        if (resto == 11) {
            return "0";
        }
        if (resto == 10) {
            return "K";
        }
        return String.valueOf(resto);
    }

    /** Devuelve null si el RUN es valido o el mensaje de error si no lo es. */
    public static String validar(String valor) {
        if (valor == null || valor.isBlank()) {
            return "Ingresa tu RUN.";
        }

        String limpio = valor.trim().toUpperCase();

        if (limpio.contains(".") || limpio.contains("-")) {
            return "Escribe el RUN sin puntos ni guion. Ejemplo: 19011022K.";
        }
        if (limpio.length() < 7 || limpio.length() > 9) {
            return "El RUN debe tener entre 7 y 9 caracteres.";
        }
        if (!limpio.matches("^[0-9]+[0-9K]$")) {
            return "El RUN solo admite numeros y una K final como digito verificador.";
        }

        String cuerpo = limpio.substring(0, limpio.length() - 1);
        String dv = limpio.substring(limpio.length() - 1);

        if (!digitoVerificador(cuerpo).equals(dv)) {
            return "El RUN no es valido: el digito verificador no corresponde.";
        }
        return null;
    }

    public static boolean esValido(String valor) {
        return validar(valor) == null;
    }
}
