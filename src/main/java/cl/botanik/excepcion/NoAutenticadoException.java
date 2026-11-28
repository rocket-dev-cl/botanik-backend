package cl.botanik.excepcion;

/** Credenciales o token de renovacion invalidos. Se responde 401. */
public class NoAutenticadoException extends RuntimeException {

    public NoAutenticadoException(String mensaje) {
        super(mensaje);
    }
}
