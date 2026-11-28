package cl.botanik.controlador;

import cl.botanik.config.OpenApiConfig;
import cl.botanik.dto.LoginSolicitud;
import cl.botanik.dto.SesionDto;
import cl.botanik.dto.UsuarioDto;
import cl.botanik.dto.UsuarioSolicitud;
import cl.botanik.seguridad.PropiedadesJwt;
import cl.botanik.seguridad.UsuarioAutenticado;
import cl.botanik.servicio.AutenticacionServicio;
import cl.botanik.servicio.AutenticacionServicio.SesionEmitida;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * Endpoints de sesion.
 *
 * El token de renovacion nunca aparece en el cuerpo de una respuesta: viaja en
 * la cookie "botanik_renovacion", que es:
 *   - HttpOnly: JavaScript no puede leerla, asi un ataque XSS no la roba;
 *   - SameSite=Strict: el navegador no la envia desde otros sitios (CSRF);
 *   - Path=/api/v1/auth: solo viaja a estos endpoints, no a toda la API.
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticacion", description = "Inicio de sesion con JWT, renovacion y cierre")
public class AutenticacionControlador {

    static final String COOKIE = "botanik_renovacion";
    private static final String RUTA_COOKIE = "/api/v1/auth";

    private final AutenticacionServicio servicio;
    private final boolean cookieSegura;

    public AutenticacionControlador(AutenticacionServicio servicio, PropiedadesJwt propiedades) {
        this.servicio = servicio;
        this.cookieSegura = propiedades.cookieSegura();
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesion",
            description = "Valida correo y contrasena. Devuelve el token de acceso (JWT) y deja el de renovacion en una cookie httpOnly.")
    @ApiResponse(responseCode = "200", description = "Sesion iniciada")
    @ApiResponse(responseCode = "401", description = "Correo o contrasena incorrectos")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "Administrador", value = """
{ "correo": "camila.rojas@profesor.duoc.cl", "contrasena": "botanik123" }
                    """),
            @ExampleObject(name = "Vendedor", value = """
{ "correo": "v.cortes@duoc.cl", "contrasena": "botanik123" }
                    """),
            @ExampleObject(name = "Cliente", value = """
{ "correo": "josefa.navarro@gmail.com", "contrasena": "botanik123" }
                    """),
            @ExampleObject(name = "Contrasena incorrecta (401)", value = """
{ "correo": "camila.rojas@profesor.duoc.cl", "contrasena": "otraclave" }
                    """)}))
    public ResponseEntity<SesionDto> iniciarSesion(@Valid @RequestBody LoginSolicitud solicitud) {
        return responder(HttpStatus.OK, servicio.iniciarSesion(solicitud.correo(), solicitud.contrasena()));
    }

    @PostMapping("/registro")
    @Operation(summary = "Registrar un cliente",
            description = "Crea una cuenta con perfil cliente y deja la sesion iniciada.")
    @ApiResponse(responseCode = "201", description = "Cuenta creada")
    @ApiResponse(responseCode = "400", description = "Datos invalidos")
    @ApiResponse(responseCode = "409", description = "RUN o correo ya registrados")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "Cliente nuevo", value = """
{
  "run": "22333444K",
  "nombre": "Ana",
  "apellidos": "Paz Rojas",
  "correo": "ana.paz@gmail.com",
  "contrasena": "clave123",
  "fechaNacimiento": "2001-04-12",
  "region": "13",
  "comuna": "13123",
  "direccion": "Los Aromos 45",
  "telefono": "+56 9 1234 5678"
}
                    """),
            @ExampleObject(name = "Datos invalidos (400)", value = """
{
  "run": "19011022K",
  "nombre": "Ana",
  "apellidos": "Paz Rojas",
  "correo": "ana@hotmail.com",
  "contrasena": "123",
  "region": "13",
  "comuna": "13123",
  "direccion": "Los Aromos 45"
}
                    """),
            @ExampleObject(name = "RUN ya registrado (409)", value = """
{
  "run": "176543213",
  "nombre": "Josefa",
  "apellidos": "Navarro Lillo",
  "correo": "otra.josefa@gmail.com",
  "contrasena": "clave123",
  "region": "13",
  "comuna": "13110",
  "direccion": "Avenida Vicuna Mackenna 8400"
}
                    """)}))
    public ResponseEntity<SesionDto> registrar(@Valid @RequestBody UsuarioSolicitud solicitud) {
        return responder(HttpStatus.CREATED, servicio.registrar(solicitud));
    }

    @PostMapping("/renovar")
    @Operation(summary = "Renovar el token de acceso",
            description = "Usa la cookie de renovacion para emitir un JWT nuevo. La cookie se rota: la anterior deja de servir.")
    @ApiResponse(responseCode = "200", description = "Token renovado")
    @ApiResponse(responseCode = "401", description = "Sin sesion, vencida o revocada")
    public ResponseEntity<SesionDto> renovar(@CookieValue(name = COOKIE, required = false) String tokenRenovacion) {
        return responder(HttpStatus.OK, servicio.renovar(tokenRenovacion));
    }

    @PostMapping("/logout")
    @Operation(summary = "Cerrar sesion", description = "Revoca el token de renovacion y borra la cookie.")
    @ApiResponse(responseCode = "204", description = "Sesion cerrada")
    public ResponseEntity<Void> cerrarSesion(@CookieValue(name = COOKIE, required = false) String tokenRenovacion) {
        servicio.cerrarSesion(tokenRenovacion);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .build();
    }

    @GetMapping("/yo")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Usuario de la sesion actual")
    @ApiResponse(responseCode = "200", description = "Datos del usuario autenticado")
    @ApiResponse(responseCode = "401", description = "Sin token o token invalido")
    public UsuarioDto yo(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return servicio.usuarioActual(usuario.run());
    }

    private ResponseEntity<SesionDto> responder(HttpStatus estado, SesionEmitida emitida) {
        return ResponseEntity.status(estado)
                .header(HttpHeaders.SET_COOKIE, cookie(emitida.tokenRenovacion(), emitida.vidaRenovacion()).toString())
                .body(emitida.sesion());
    }

    private ResponseCookie cookie(String valor, Duration vida) {
        return ResponseCookie.from(COOKIE, valor)
                .httpOnly(true)
                .secure(cookieSegura)
                .sameSite("Strict")
                .path(RUTA_COOKIE)
                .maxAge(vida)
                .build();
    }
}
