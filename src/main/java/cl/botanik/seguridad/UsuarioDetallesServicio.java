package cl.botanik.seguridad;

import cl.botanik.repositorio.UsuarioRepositorio;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Le dice a Spring Security como buscar un usuario por su correo durante el
 * login. Con este servicio y el PasswordEncoder, el AuthenticationManager
 * compara la contrasena ingresada contra el hash BCrypt guardado.
 */
@Service
public class UsuarioDetallesServicio implements UserDetailsService {

    private final UsuarioRepositorio usuarios;

    public UsuarioDetallesServicio(UsuarioRepositorio usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        return usuarios.findByCorreoIgnoreCase(correo.trim())
                .map(usuario -> User.withUsername(usuario.getCorreo())
                        .password(usuario.getContrasena())
                        .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name())))
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("No existe el usuario."));
    }
}
