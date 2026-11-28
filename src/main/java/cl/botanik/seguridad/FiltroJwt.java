package cl.botanik.seguridad;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Filtro que corre una vez por solicitud, antes de los controladores.
 *
 * 1. Busca la cabecera "Authorization: Bearer <token>".
 * 2. Si no hay token, deja pasar la solicitud como anonima: las reglas de
 *    SeguridadConfig deciden si la ruta es publica o no.
 * 3. Si hay token, lo verifica. Si es valido, registra al usuario y su rol en
 *    el SecurityContext. Si es invalido o vencio, corta con 401, incluso en
 *    rutas publicas: un token presentado y malo es un error, no un anonimo.
 *    Asi el frontend se entera y lo renueva, en vez de comprar "como invitado"
 *    sin darse cuenta.
 *
 * No es un @Component a proposito: Spring Boot registra todo Filter que sea
 * bean tambien como filtro del servidor, y correria fuera de la cadena de
 * seguridad. Se crea solo dentro de SeguridadConfig.
 */
public class FiltroJwt extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final JwtServicio jwtServicio;
    private final RespuestasSeguridad respuestas;

    public FiltroJwt(JwtServicio jwtServicio, RespuestasSeguridad respuestas) {
        this.jwtServicio = jwtServicio;
        this.respuestas = respuestas;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
            throws ServletException, IOException {

        String cabecera = req.getHeader(HttpHeaders.AUTHORIZATION);

        if (cabecera == null || !cabecera.startsWith(PREFIJO)) {
            cadena.doFilter(req, res);
            return;
        }

        try {
            UsuarioAutenticado usuario = jwtServicio.verificar(cabecera.substring(PREFIJO.length()));
            var autoridades = List.of(new SimpleGrantedAuthority("ROLE_" + usuario.rol().name()));
            var autenticacion = new UsernamePasswordAuthenticationToken(usuario, null, autoridades);
            SecurityContextHolder.getContext().setAuthentication(autenticacion);
        } catch (ExpiredJwtException e) {
            rechazar(req, res, "La sesion expiro. Renueva el token.");
            return;
        } catch (JwtException | IllegalArgumentException e) {
            rechazar(req, res, "El token no es valido.");
            return;
        }

        cadena.doFilter(req, res);
    }

    private void rechazar(HttpServletRequest req, HttpServletResponse res, String mensaje) throws IOException {
        SecurityContextHolder.clearContext();
        req.setAttribute(RespuestasSeguridad.ATRIBUTO_ERROR, mensaje);
        respuestas.commence(req, res, new InsufficientAuthenticationException(mensaje));
    }
}
