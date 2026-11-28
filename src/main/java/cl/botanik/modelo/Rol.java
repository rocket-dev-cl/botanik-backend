package cl.botanik.modelo;

/**
 * Perfiles del sistema (Anexo 1).
 * ADMINISTRADOR: acceso total.
 * VENDEDOR: ve productos y boletas, sin modificar nada.
 * CLIENTE: solo la tienda y sus propias compras.
 *
 * Spring Security los recibe como autoridades "ROLE_ADMINISTRADOR", etc.
 */
public enum Rol {
    ADMINISTRADOR,
    VENDEDOR,
    CLIENTE;

    /** Valor que viaja al frontend: "administrador", "vendedor", "cliente". */
    public String clave() {
        return name().toLowerCase();
    }

    public static Rol desdeClave(String clave) {
        return Rol.valueOf(clave.trim().toUpperCase());
    }
}
