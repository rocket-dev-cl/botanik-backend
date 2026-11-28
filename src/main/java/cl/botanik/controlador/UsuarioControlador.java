package cl.botanik.controlador;

import cl.botanik.config.OpenApiConfig;
import cl.botanik.dto.BoletaDto;
import cl.botanik.dto.UsuarioDto;
import cl.botanik.dto.UsuarioSolicitud;
import cl.botanik.seguridad.UsuarioAutenticado;
import cl.botanik.servicio.UsuarioServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * CRUD de usuarios.
 *
 * Aca se usa la segunda capa de seguridad, @PreAuthorize, porque el permiso
 * depende del dato: un cliente puede leer y editar SU usuario (su RUN coincide
 * con el del token), pero no el de otra persona.
 */
@RestController
@RequestMapping("/api/v1/usuarios")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
@Tag(name = "Usuarios", description = "Mantenedor de usuarios y perfil propio")
public class UsuarioControlador {

    private static final String ADMIN_O_PROPIO =
            "hasRole('ADMINISTRADOR') or #run.toUpperCase() == authentication.principal.run";

    private final UsuarioServicio servicio;

    public UsuarioControlador(UsuarioServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Listar usuarios", description = "Solo administrador.")
    @ApiResponse(responseCode = "200", description = "Listado de usuarios")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    public List<UsuarioDto> listar() {
        return servicio.listar();
    }

    @GetMapping("/{run}")
    @PreAuthorize(ADMIN_O_PROPIO)
    @Operation(summary = "Obtener un usuario", description = "Administrador, o el propio usuario.")
    @ApiResponse(responseCode = "200", description = "Usuario encontrado")
    @ApiResponse(responseCode = "403", description = "No es tu usuario")
    @ApiResponse(responseCode = "404", description = "No existe")
    public UsuarioDto obtener(@Parameter(description = "RUN sin puntos ni guion", examples = {
            @ExampleObject(name = "Cliente Josefa (probar con su propio token)", value = "176543213"),
            @ExampleObject(name = "Administradora Camila", value = "123456785")}) @PathVariable String run) {
        return servicio.obtener(run);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Crear un usuario", description = "Solo administrador. Puede asignar cualquier perfil.")
    @ApiResponse(responseCode = "201", description = "Usuario creado")
    @ApiResponse(responseCode = "400", description = "Datos invalidos (RUN, correo, contrasena...)")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    @ApiResponse(responseCode = "409", description = "RUN o correo ya registrados")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "Vendedor nuevo", value = """
{
  "run": "187654327",
  "nombre": "Tomas",
  "apellidos": "Reyes Soto",
  "correo": "t.reyes@duoc.cl",
  "contrasena": "vende123",
  "tipo": "vendedor",
  "region": "05",
  "comuna": "05101",
  "direccion": "Avenida Brasil 1500"
}
                    """),
            @ExampleObject(name = "Correo repetido (409)", value = """
{
  "run": "112223339",
  "nombre": "Camila",
  "apellidos": "Rojas",
  "correo": "camila.rojas@profesor.duoc.cl",
  "contrasena": "clave123",
  "tipo": "cliente",
  "region": "13",
  "comuna": "13123",
  "direccion": "Avenida Providencia 1234"
}
                    """)}))
    public ResponseEntity<UsuarioDto> crear(@Valid @RequestBody UsuarioSolicitud solicitud) {
        UsuarioDto creado = servicio.crear(solicitud);
        return ResponseEntity.created(URI.create("/api/v1/usuarios/" + creado.run())).body(creado);
    }

    @PutMapping("/{run}")
    @PreAuthorize(ADMIN_O_PROPIO)
    @Operation(summary = "Actualizar un usuario",
            description = "Administrador, o el propio usuario. Solo el administrador cambia el perfil. La contrasena es opcional.")
    @ApiResponse(responseCode = "200", description = "Usuario actualizado")
    @ApiResponse(responseCode = "400", description = "Datos invalidos")
    @ApiResponse(responseCode = "403", description = "No es tu usuario")
    @ApiResponse(responseCode = "409", description = "Correo en uso o se quedaria sin administradores")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "Ascender a administrador", value = """
{
  "nombre": "Tomas",
  "apellidos": "Reyes Soto",
  "correo": "t.reyes@duoc.cl",
  "tipo": "administrador",
  "region": "05",
  "comuna": "05101",
  "direccion": "Avenida Brasil 1500, departamento 32"
}
                    """)}))
    public UsuarioDto actualizar(@Parameter(example = "187654327") @PathVariable String run, @Valid @RequestBody UsuarioSolicitud solicitud,
                                 @AuthenticationPrincipal UsuarioAutenticado quien) {
        return servicio.actualizar(run, solicitud, quien);
    }

    @DeleteMapping("/{run}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Eliminar un usuario",
            description = "Solo administrador. Sus boletas se conservan como compras sin cuenta.")
    @ApiResponse(responseCode = "204", description = "Usuario eliminado")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    @ApiResponse(responseCode = "409", description = "Es tu propia cuenta o el ultimo administrador")
    public ResponseEntity<Void> eliminar(@Parameter(examples = {
            @ExampleObject(name = "Usuario creado en la demo", value = "187654327"),
            @ExampleObject(name = "Tu propia cuenta (409)", value = "123456785")}) @PathVariable String run, @AuthenticationPrincipal UsuarioAutenticado quien) {
        servicio.eliminar(run, quien);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{run}/boletas")
    @PreAuthorize(ADMIN_O_PROPIO)
    @Operation(summary = "Historial de compras de un usuario", description = "Administrador, o el propio usuario.")
    @ApiResponse(responseCode = "200", description = "Boletas del usuario, de la mas reciente a la mas antigua")
    @ApiResponse(responseCode = "403", description = "No es tu usuario")
    public List<BoletaDto> boletas(@Parameter(example = "176543213") @PathVariable String run) {
        return servicio.boletasDe(run);
    }
}
