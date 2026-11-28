package cl.botanik.servicio;

import cl.botanik.dto.UsuarioSolicitud;
import cl.botanik.excepcion.ConflictoException;
import cl.botanik.modelo.Comuna;
import cl.botanik.modelo.Region;
import cl.botanik.modelo.Rol;
import cl.botanik.modelo.Usuario;
import cl.botanik.repositorio.BoletaRepositorio;
import cl.botanik.repositorio.TokenRenovacionRepositorio;
import cl.botanik.repositorio.UsuarioRepositorio;
import cl.botanik.seguridad.UsuarioAutenticado;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServicioTest {

    @Mock
    private UsuarioRepositorio usuarios;
    @Mock
    private BoletaRepositorio boletas;
    @Mock
    private TokenRenovacionRepositorio tokens;
    @Mock
    private RegionServicio regiones;
    @Mock
    private PasswordEncoder codificador;

    @InjectMocks
    private UsuarioServicio servicio;

    private static final UsuarioAutenticado ADMIN =
            new UsuarioAutenticado("123456785", "camila.rojas@profesor.duoc.cl", "Camila", Rol.ADMINISTRADOR);

    @Test
    @DisplayName("el registro publico crea siempre un cliente y guarda la contrasena como hash")
    void registroFuerzaCliente() {
        // Aunque alguien mande "administrador" en la solicitud, el registro lo ignora.
        UsuarioSolicitud solicitud = new UsuarioSolicitud("212345660", "Ana", "Paz", "ANA.PAZ@gmail.com", "clave1",
                null, "administrador", "13", "13123", "Los Crisantemos 123", "");
        when(regiones.comunaValida("13123", "13")).thenReturn(new Comuna("13123", "Providencia", 1, new Region("13", "RM", 7)));
        when(codificador.encode("clave1")).thenReturn("$2a$10$hash");
        when(usuarios.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        Usuario creado = servicio.registrar(solicitud);

        assertEquals(Rol.CLIENTE, creado.getRol());
        assertEquals("$2a$10$hash", creado.getContrasena());
        assertEquals("ana.paz@gmail.com", creado.getCorreo());
    }

    @Test
    @DisplayName("el administrador no puede eliminar su propia cuenta")
    void noSeEliminaASiMismo() {
        Usuario camila = new Usuario("123456785");
        camila.setRol(Rol.ADMINISTRADOR);
        when(usuarios.findById("123456785")).thenReturn(Optional.of(camila));

        assertThrows(ConflictoException.class, () -> servicio.eliminar("123456785", ADMIN));
        verify(usuarios, never()).delete(any());
    }

    @Test
    @DisplayName("no se puede eliminar al ultimo administrador")
    void quedaAlMenosUnAdministrador() {
        Usuario diego = new Usuario("156782343");
        diego.setRol(Rol.ADMINISTRADOR);
        when(usuarios.findById("156782343")).thenReturn(Optional.of(diego));
        when(usuarios.countByRol(Rol.ADMINISTRADOR)).thenReturn(1L);

        assertThrows(ConflictoException.class, () -> servicio.eliminar("156782343", ADMIN));
    }
}
