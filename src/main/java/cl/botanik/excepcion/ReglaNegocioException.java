package cl.botanik.excepcion;

/**
 * Los datos tienen el formato correcto pero violan una regla del negocio
 * (subcategoria de otra categoria, precio de oferta mayor al normal...).
 * Si se indica el campo, el frontend muestra el mensaje junto a ese campo.
 * Se responde 400.
 */
public class ReglaNegocioException extends RuntimeException {

    private final String campo;

    public ReglaNegocioException(String mensaje) {
        this(null, mensaje);
    }

    public ReglaNegocioException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
