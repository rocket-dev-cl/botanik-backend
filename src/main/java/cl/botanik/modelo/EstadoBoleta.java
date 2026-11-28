package cl.botanik.modelo;

/**
 * Ciclo de vida de una boleta. Se guarda como texto en la base para que un
 * cambio de orden en el enum no altere los datos existentes.
 */
public enum EstadoBoleta {
    PENDIENTE("Pendiente"),
    PREPARACION("En preparacion"),
    DESPACHADA("Despachada"),
    ENTREGADA("Entregada"),
    CANCELADA("Cancelada");

    private final String nombre;

    EstadoBoleta(String nombre) {
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }

    public String clave() {
        return name().toLowerCase();
    }

    public static EstadoBoleta desdeClave(String clave) {
        return EstadoBoleta.valueOf(clave.trim().toUpperCase());
    }
}
