package cl.botanik.servicio;

import cl.botanik.dto.BoletaDto;
import cl.botanik.dto.UsuarioDto;
import cl.botanik.dto.UsuarioSolicitud;
import cl.botanik.excepcion.ConflictoException;
import cl.botanik.excepcion.RecursoNoEncontradoException;
import cl.botanik.excepcion.ReglaNegocioException;
import cl.botanik.modelo.Rol;
import cl.botanik.modelo.Usuario;
import cl.botanik.repositorio.BoletaRepositorio;
import cl.botanik.repositorio.TokenRenovacionRepositorio;
import cl.botanik.repositorio.UsuarioRepositorio;
import cl.botanik.seguridad.UsuarioAutenticado;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Logica de negocio de usuarios.
 *
 * Tres caminos crean o modifican usuarios y cada uno tiene sus limites:
 *   - registro publico: siempre crea un CLIENTE, sin importar lo que se envie;
 *   - mantenedor del administrador: puede asignar cualquier perfil;
 *   - perfil propio: edita sus datos, pero nunca su propio perfil (rol).
 */
@Service
@Transactional
public class UsuarioServicio {

    private final UsuarioRepositorio usuarios;
    private final BoletaRepositorio boletas;
    private final TokenRenovacionRepositorio tokens;
    private final RegionServicio regiones;
    private final PasswordEncoder codificador;

    public UsuarioServicio(UsuarioRepositorio usuarios, BoletaRepositorio boletas,
                           TokenRenovacionRepositorio tokens, RegionServicio regiones,
                           PasswordEncoder codificador) {
        this.usuarios = usuarios;
        this.boletas = boletas;
        this.tokens = tokens;
        this.regiones = regiones;
        this.codificador = codificador;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto> listar() {
        return usuarios.findAllByOrderByApellidosAsc().stream().map(UsuarioDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDto obtener(String run) {
        return UsuarioDto.desde(buscar(run));
    }

    @Transactional(readOnly = true)
    public List<BoletaDto> boletasDe(String run) {
        buscar(run);
        return boletas.findByUsuarioRunOrderByIdDesc(normalizarRun(run)).stream().map(BoletaDto::desde).toList();
    }

    /** Registro publico desde la tienda: el perfil es siempre cliente. */
    public Usuario registrar(UsuarioSolicitud s) {
        return crearUsuario(s, Rol.CLIENTE);
    }

    /** Alta desde el mantenedor: el administrador elige el perfil. */
    public UsuarioDto crear(UsuarioSolicitud s) {
        if (s.tipo() == null || s.tipo().isBlank()) {
            throw new ReglaNegocioException("tipo", "Selecciona un perfil.");
        }
        return UsuarioDto.desde(crearUsuario(s, Rol.desdeClave(s.tipo())));
    }

    public UsuarioDto actualizar(String run, UsuarioSolicitud s, UsuarioAutenticado quien) {
        Usuario usuario = buscar(run);
        String correo = s.correo().trim().toLowerCase();

        usuarios.findByCorreoIgnoreCase(correo)
                .filter(otro -> !otro.getRun().equals(usuario.getRun()))
                .ifPresent(otro -> {
                    throw new ConflictoException("correo", "Ya existe otro usuario con ese correo.");
                });

        boolean cambioSensible = false;

        // Solo el administrador cambia perfiles, y nunca deja al sistema sin administradores.
        if (quien.esAdministrador() && s.tipo() != null && !s.tipo().isBlank()) {
            Rol nuevoRol = Rol.desdeClave(s.tipo());
            if (usuario.getRol() == Rol.ADMINISTRADOR && nuevoRol != Rol.ADMINISTRADOR) {
                exigirOtroAdministrador();
            }
            cambioSensible = nuevoRol != usuario.getRol();
            usuario.setRol(nuevoRol);
        }

        if (s.contrasena() != null && !s.contrasena().isBlank()) {
            usuario.setContrasena(codificador.encode(s.contrasena()));
            cambioSensible = true;
        }

        copiarDatos(usuario, s, correo);

        // Si cambio el perfil o la contrasena, las sesiones abiertas dejan de renovarse.
        if (cambioSensible) {
            tokens.revocarTodos(usuario.getRun(), Instant.now());
        }
        return UsuarioDto.desde(usuario);
    }

    /**
     * Las boletas del usuario se conservan (son registros de venta) y quedan
     * como compras sin cuenta asociada. Sus sesiones se eliminan.
     */
    public void eliminar(String run, UsuarioAutenticado quien) {
        Usuario usuario = buscar(run);

        if (usuario.getRun().equals(quien.run())) {
            throw new ConflictoException("No puedes eliminar tu propia cuenta.");
        }
        if (usuario.getRol() == Rol.ADMINISTRADOR) {
            exigirOtroAdministrador();
        }

        boletas.soltarUsuario(usuario.getRun());
        tokens.eliminarDeUsuario(usuario.getRun());
        usuarios.delete(usuario);
    }

    Usuario buscar(String run) {
        return usuarios.findById(normalizarRun(run))
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario " + run + " no existe."));
    }

    private Usuario crearUsuario(UsuarioSolicitud s, Rol rol) {
        if (s.run() == null || s.run().isBlank()) {
            throw new ReglaNegocioException("run", "Ingresa tu RUN.");
        }
        if (s.contrasena() == null || s.contrasena().isBlank()) {
            throw new ReglaNegocioException("contrasena", "Ingresa una contrasena.");
        }

        String run = normalizarRun(s.run());
        String correo = s.correo().trim().toLowerCase();

        if (usuarios.existsById(run)) {
            throw new ConflictoException("run", "Ya existe un usuario con ese RUN.");
        }
        if (usuarios.existsByCorreoIgnoreCase(correo)) {
            throw new ConflictoException("correo", "Ya existe un usuario con ese correo.");
        }

        Usuario usuario = new Usuario(run);
        usuario.setRol(rol);
        usuario.setContrasena(codificador.encode(s.contrasena()));
        copiarDatos(usuario, s, correo);
        return usuarios.save(usuario);
    }

    private void copiarDatos(Usuario usuario, UsuarioSolicitud s, String correo) {
        usuario.setNombre(s.nombre().trim());
        usuario.setApellidos(s.apellidos().trim());
        usuario.setCorreo(correo);
        usuario.setFechaNacimiento(s.fechaNacimiento());
        usuario.setComuna(regiones.comunaValida(s.comuna(), s.region()));
        usuario.setDireccion(s.direccion().trim());
        usuario.setTelefono(s.telefono() == null || s.telefono().isBlank() ? null : s.telefono().trim());
    }

    private void exigirOtroAdministrador() {
        if (usuarios.countByRol(Rol.ADMINISTRADOR) <= 1) {
            throw new ConflictoException("Debe quedar al menos un administrador en el sistema.");
        }
    }

    private static String normalizarRun(String run) {
        return run.trim().toUpperCase();
    }
}
