package cl.botanik.controlador;

import cl.botanik.config.OpenApiConfig;
import cl.botanik.dto.ProductoDto;
import cl.botanik.dto.ProductoSolicitud;
import cl.botanik.servicio.ProductoServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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
 * CRUD de productos. La lectura es publica (la tienda la necesita sin sesion);
 * crear, modificar y eliminar es solo del administrador (ver SeguridadConfig).
 */
@RestController
@RequestMapping("/api/v1/productos")
@Tag(name = "Productos", description = "Catalogo de la tienda")
public class ProductoControlador {

    private final ProductoServicio servicio;

    public ProductoControlador(ProductoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Listar productos", description = "Publico. Catalogo completo ordenado por codigo.")
    @ApiResponse(responseCode = "200", description = "Listado de productos")
    public List<ProductoDto> listar() {
        return servicio.listar();
    }

    @GetMapping("/criticos")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Productos en stock critico",
            description = "Administrador y vendedor. Productos con stock igual o menor a su stock critico.")
    @ApiResponse(responseCode = "200", description = "Productos en alerta")
    @ApiResponse(responseCode = "401", description = "Sin sesion")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    public List<ProductoDto> listarCriticos() {
        return servicio.listarCriticos();
    }

    @GetMapping("/{codigo}")
    @Operation(summary = "Obtener un producto", description = "Publico.")
    @ApiResponse(responseCode = "200", description = "Producto encontrado")
    @ApiResponse(responseCode = "404", description = "No existe")
    public ProductoDto obtener(@Parameter(example = "PL-001") @PathVariable String codigo) {
        return servicio.obtener(codigo);
    }

    @PostMapping
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Crear un producto", description = "Solo administrador.")
    @ApiResponse(responseCode = "201", description = "Producto creado")
    @ApiResponse(responseCode = "400", description = "Datos invalidos")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    @ApiResponse(responseCode = "409", description = "El codigo ya existe")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "Producto nuevo", value = """
{
  "codigo": "PL-900",
  "nombre": "Ficus lyrata",
  "descripcion": "Arbol de interior de hojas grandes en forma de violin. Necesita luz indirecta abundante.",
  "precio": 19990,
  "stock": 6,
  "stockCritico": 2,
  "categoria": "plantas",
  "subcategoria": "interior",
  "etiquetas": ["arbol", "purificadora"],
  "destacado": false,
  "imagen": "img/productos/pl-001.jpg"
}
                    """),
            @ExampleObject(name = "Codigo repetido (409)", value = """
{
  "codigo": "PL-001",
  "nombre": "Ficus lyrata",
  "descripcion": "Arbol de interior de hojas grandes en forma de violin. Necesita luz indirecta abundante.",
  "precio": 19990,
  "stock": 6,
  "stockCritico": 2,
  "categoria": "plantas",
  "subcategoria": "interior",
  "etiquetas": ["arbol", "purificadora"],
  "destacado": false,
  "imagen": "img/productos/pl-001.jpg"
}
                    """),
            @ExampleObject(name = "Datos invalidos (400)", value = """
{ "codigo": "X", "nombre": "", "precio": -1, "stock": 3, "categoria": "plantas", "subcategoria": "interior" }
                    """),
            @ExampleObject(name = "Subcategoria de otra categoria (400)", value = """
{
  "codigo": "PL-901",
  "nombre": "Ficus lyrata",
  "descripcion": "Arbol de interior de hojas grandes en forma de violin. Necesita luz indirecta abundante.",
  "precio": 19990,
  "stock": 6,
  "stockCritico": 2,
  "categoria": "plantas",
  "subcategoria": "poda",
  "etiquetas": ["arbol", "purificadora"],
  "destacado": false,
  "imagen": "img/productos/pl-001.jpg"
}
                    """)}))
    public ResponseEntity<ProductoDto> crear(@Valid @RequestBody ProductoSolicitud solicitud) {
        ProductoDto creado = servicio.crear(solicitud);
        return ResponseEntity.created(URI.create("/api/v1/productos/" + creado.codigo())).body(creado);
    }

    @PutMapping("/{codigo}")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Actualizar un producto", description = "Solo administrador. El codigo no cambia.")
    @ApiResponse(responseCode = "200", description = "Producto actualizado")
    @ApiResponse(responseCode = "400", description = "Datos invalidos")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    @ApiResponse(responseCode = "404", description = "No existe")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "Poner en oferta y reponer stock", value = """
{
  "codigo": "PL-900",
  "nombre": "Ficus lyrata",
  "descripcion": "Arbol de interior de hojas grandes en forma de violin. Necesita luz indirecta abundante.",
  "precio": 19990,
  "precioOferta": 14990,
  "stock": 10,
  "stockCritico": 2,
  "categoria": "plantas",
  "subcategoria": "interior",
  "etiquetas": ["arbol", "purificadora"],
  "destacado": false,
  "imagen": "img/productos/pl-001.jpg"
}
                    """)}))
    public ProductoDto actualizar(@Parameter(example = "PL-900") @PathVariable String codigo, @Valid @RequestBody ProductoSolicitud solicitud) {
        return servicio.actualizar(codigo, solicitud);
    }

    @DeleteMapping("/{codigo}")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Eliminar un producto",
            description = "Solo administrador. Las boletas que lo vendieron conservan sus datos.")
    @ApiResponse(responseCode = "204", description = "Producto eliminado")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    @ApiResponse(responseCode = "404", description = "No existe")
    public ResponseEntity<Void> eliminar(@Parameter(example = "PL-900") @PathVariable String codigo) {
        servicio.eliminar(codigo);
        return ResponseEntity.noContent().build();
    }
}
