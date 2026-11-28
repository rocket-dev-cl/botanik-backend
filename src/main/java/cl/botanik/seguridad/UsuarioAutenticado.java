package cl.botanik.seguridad;

import cl.botanik.modelo.Rol;

/**
 * Quien hace la solicitud, reconstruido a partir del JWT.
 *
 * Se arma con los datos del token y sin consultar la base: verificar la firma
 * basta para confiar en ellos. Es lo que hace a la API "sin estado" y evita
 * una consulta extra en cada solicitud.
 */
public record UsuarioAutenticado(String run, String correo, String nombre, Rol rol) {

    public boolean esAdministrador() {
        return rol == Rol.ADMINISTRADOR;
    }
}
