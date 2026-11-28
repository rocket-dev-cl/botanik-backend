package cl.botanik.controlador;

import cl.botanik.config.OpenApiConfig;
import cl.botanik.dto.BoletaDto;
import cl.botanik.dto.BoletaSolicitud;
import cl.botanik.dto.EstadoDto;
import cl.botanik.dto.EstadoSolicitud;
import cl.botanik.seguridad.UsuarioAutenticado;
import cl.botanik.servicio.BoletaServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * Ventas. Cualquiera puede comprar (tambien sin cuenta); el historial lo ven
 * administrador y vendedor; el estado lo cambia solo el administrador.
 */
@RestController
@RequestMapping("/api/v1/boletas")
@Tag(name = "Boletas", description = "Compras y su detalle")
public class BoletaControlador {

    private final BoletaServicio servicio;

    public BoletaControlador(BoletaServicio servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    @Operation(summary = "Registrar una compra",
            description = "Publico. Si viene un token, la boleta queda asociada al usuario; si no, es una compra como invitado. "
                    + "Los precios y el descuento los calcula el servidor.")
    @ApiResponse(responseCode = "201", description = "Boleta creada y stock descontado")
    @ApiResponse(responseCode = "400", description = "Datos invalidos, producto inexistente o cupon desconocido")
    @ApiResponse(responseCode = "409", description = "Stock insuficiente")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "Compra con cupon", value = """
{
  "nombre": "Pedro",
  "apellidos": "Soto Valdes",
  "correo": "pedro.soto@gmail.com",
  "region": "13",
  "comuna": "13101",
  "direccion": "Los Crisantemos 123",
  "indicaciones": "Dejar en conserjeria",
  "cupon": "VERDE5000",
  "lineas": [
    { "codigo": "HR-002", "cantidad": 3 },
    { "codigo": "PL-001", "cantidad": 1 }
  ]
}
                    """),
            @ExampleObject(name = "Sin stock suficiente (409)", value = """
{
  "nombre": "Pedro",
  "apellidos": "Soto Valdes",
  "correo": "pedro.soto@gmail.com",
  "region": "13",
  "comuna": "13101",
  "direccion": "Los Crisantemos 123",
  "indicaciones": "Dejar en conserjeria",
  "cupon": "",
  "lineas": [ { "codigo": "SF-005", "cantidad": 1 } ]
}
                    """),
            @ExampleObject(name = "Cupon inexistente (400)", value = """
{
  "nombre": "Pedro",
  "apellidos": "Soto Valdes",
  "correo": "pedro.soto@gmail.com",
  "region": "13",
  "comuna": "13101",
  "direccion": "Los Crisantemos 123",
  "indicaciones": "Dejar en conserjeria",
  "cupon": "GRATIS100",
  "lineas": [ { "codigo": "PL-001", "cantidad": 1 } ]
}
                    """)}))
    public ResponseEntity<BoletaDto> crear(@Valid @RequestBody BoletaSolicitud solicitud,
                                           @AuthenticationPrincipal UsuarioAutenticado comprador) {
        BoletaDto creada = servicio.crear(solicitud, comprador);
        return ResponseEntity.created(URI.create("/api/v1/boletas/" + creada.numero())).body(creada);
    }

    @GetMapping
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Listar boletas", description = "Administrador y vendedor. De la mas reciente a la mas antigua.")
    @ApiResponse(responseCode = "200", description = "Listado de boletas")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    public List<BoletaDto> listar() {
        return servicio.listar();
    }

    @GetMapping("/estados")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Estados posibles de una boleta", description = "Administrador y vendedor.")
    @ApiResponse(responseCode = "200", description = "Listado de estados")
    public List<EstadoDto> estados() {
        return servicio.estados();
    }

    @GetMapping("/{numero}")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Obtener una boleta con su detalle", description = "Administrador y vendedor.")
    @ApiResponse(responseCode = "200", description = "Boleta encontrada")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    @ApiResponse(responseCode = "404", description = "No existe")
    public BoletaDto obtener(@Parameter(example = "ORD-1001") @PathVariable String numero) {
        return servicio.obtener(numero);
    }

    @PatchMapping("/{numero}/estado")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Cambiar el estado de una boleta",
            description = "Solo administrador. Al cancelar, el stock vuelve al inventario. Una boleta cancelada no se reabre.")
    @ApiResponse(responseCode = "200", description = "Estado actualizado")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    @ApiResponse(responseCode = "409", description = "La boleta esta cancelada")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "Despachar", value = """
{ "estado": "despachada" }
                    """),
            @ExampleObject(name = "Cancelar (devuelve el stock)", value = """
{ "estado": "cancelada" }
                    """),
            @ExampleObject(name = "Reabrir una cancelada (409)", value = """
{ "estado": "pendiente" }
                    """)}))
    public BoletaDto cambiarEstado(@Parameter(description = "La compra hecha en la demo es la siguiente al ORD-1012",
            example = "ORD-1013") @PathVariable String numero, @Valid @RequestBody EstadoSolicitud solicitud) {
        return servicio.cambiarEstado(numero, solicitud.estado());
    }
}
