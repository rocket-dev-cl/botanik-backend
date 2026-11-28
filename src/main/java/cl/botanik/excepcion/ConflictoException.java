package cl.botanik.excepcion;

/**
 * La operacion choca con el estado actual de los datos: un codigo que ya
 * existe, stock que no alcanza, una categoria con productos. Se responde 409.
 */
public class ConflictoException extends RuntimeException {

    private final String campo;

    public ConflictoException(String mensaje) {
        this(null, mensaje);
    }

    /** Con campo, el frontend muestra el mensaje junto a ese campo del formulario. */
    public ConflictoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
