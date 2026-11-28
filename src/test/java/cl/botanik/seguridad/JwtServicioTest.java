package cl.botanik.seguridad;

import cl.botanik.modelo.Rol;
import cl.botanik.modelo.Usuario;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Generacion y verificacion de JWT, sin levantar Spring. */
class JwtServicioTest {

    private static final String SECRETO = "Ym90YW5pay1zZWNyZXRvLWRlLXBydWViYXMtY29uLW1hcy1kZS0yNTYtYml0cw==";
    private static final String OTRO_SECRETO = "b3Ryby1zZWNyZXRvLWRpc3RpbnRvLXBhcmEtZmlybWFyLXRva2Vucy1mYWxzb3M=";

    private static Usuario usuario() {
        Usuario usuario = new Usuario("123456785");
        usuario.setCorreo("camila.rojas@profesor.duoc.cl");
        usuario.setNombre("Camila");
        usuario.setRol(Rol.ADMINISTRADOR);
        return usuario;
    }

    @Test
    @DisplayName("el token generado se verifica y conserva RUN, correo y rol")
    void generaYVerifica() {
        JwtServicio jwt = new JwtServicio(new PropiedadesJwt(SECRETO, 15, 7, false, 10));

        UsuarioAutenticado leido = jwt.verificar(jwt.generar(usuario()));

        assertEquals("123456785", leido.run());
        assertEquals("camila.rojas@profesor.duoc.cl", leido.correo());
        assertEquals(Rol.ADMINISTRADOR, leido.rol());
        assertEquals(900, jwt.segundosDeVida());
    }

    @Test
    @DisplayName("un token modificado no pasa la verificacion de firma")
    void rechazaTokenModificado() {
        JwtServicio jwt = new JwtServicio(new PropiedadesJwt(SECRETO, 15, 7, false, 10));
        String token = jwt.generar(usuario());
        String[] partes = token.split("\\.");
        // Se cambia el contenido (por ejemplo, para subirse a otro rol) sin poder rehacer la firma.
        String alterado = partes[0] + "." + partes[1].substring(0, partes[1].length() - 2) + "AA." + partes[2];

        assertThrows(JwtException.class, () -> jwt.verificar(alterado));
    }

    @Test
    @DisplayName("un token firmado con otra clave se rechaza")
    void rechazaOtraClave() {
        String falso = new JwtServicio(new PropiedadesJwt(OTRO_SECRETO, 15, 7, false, 10)).generar(usuario());
        JwtServicio jwt = new JwtServicio(new PropiedadesJwt(SECRETO, 15, 7, false, 10));

        assertThrows(JwtException.class, () -> jwt.verificar(falso));
    }

    @Test
    @DisplayName("un token vencido se rechaza con ExpiredJwtException")
    void rechazaVencido() {
        JwtServicio vencido = new JwtServicio(new PropiedadesJwt(SECRETO, -1, 7, false, 10));

        assertThrows(ExpiredJwtException.class, () -> vencido.verificar(vencido.generar(usuario())));
    }
}
