package cl.botanik.controlador;

import cl.botanik.config.OpenApiConfig;
import cl.botanik.dto.CategoriaDto;
import cl.botanik.dto.CategoriaSolicitud;
import cl.botanik.dto.EtiquetaDto;
import cl.botanik.servicio.CategoriaServicio;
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
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** CRUD de categorias y listado de etiquetas. */
@RestController
@Tag(name = "Categorias", description = "Taxonomia del catalogo: categorias, subcategorias y etiquetas")
public class CategoriaControlador {

    private final CategoriaServicio servicio;

    public CategoriaControlador(CategoriaServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/api/v1/categorias")
    @Operation(summary = "Listar categorias", description = "Publico. Incluye las subcategorias de cada una.")
    @ApiResponse(responseCode = "200", description = "Listado de categorias")
    public List<CategoriaDto> listar() {
        return servicio.listar();
    }

    @GetMapping("/api/v1/categorias/{id}")
    @Operation(summary = "Obtener una categoria", description = "Publico.")
    @ApiResponse(responseCode = "200", description = "Categoria encontrada")
    @ApiResponse(responseCode = "404", description = "No existe")
    public CategoriaDto obtener(@Parameter(example = "plantas") @PathVariable String id) {
        return servicio.obtener(id);
    }

    @PostMapping("/api/v1/categorias")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Crear una categoria", description = "Solo administrador.")
    @ApiResponse(responseCode = "201", description = "Categoria creada")
    @ApiResponse(responseCode = "400", description = "Datos invalidos")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    @ApiResponse(responseCode = "409", description = "El identificador ya existe")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "Categoria nueva", value = """
{
  "id": "semillas",
  "nombre": "Semillas",
  "subcategorias": [
    { "id": "hortalizas", "nombre": "Hortalizas" },
    { "id": "flores", "nombre": "Flores" }
  ]
}
                    """),
            @ExampleObject(name = "Identificador repetido (409)", value = """
{ "id": "plantas", "nombre": "Plantas", "subcategorias": [] }
                    """)}))
    public ResponseEntity<CategoriaDto> crear(@Valid @RequestBody CategoriaSolicitud solicitud) {
        CategoriaDto creada = servicio.crear(solicitud);
        return ResponseEntity.created(URI.create("/api/v1/categorias/" + creada.id())).body(creada);
    }

    @PutMapping("/api/v1/categorias/{id}")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Actualizar una categoria",
            description = "Solo administrador. Sincroniza las subcategorias: agrega, renombra y quita las que no tengan productos.")
    @ApiResponse(responseCode = "200", description = "Categoria actualizada")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    @ApiResponse(responseCode = "404", description = "No existe")
    @ApiResponse(responseCode = "409", description = "Se intento quitar una subcategoria con productos")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "Renombrar y cambiar subcategorias", value = """
{
  "nombre": "Semillas y bulbos",
  "subcategorias": [
    { "id": "hortalizas", "nombre": "Hortalizas" },
    { "id": "bulbos", "nombre": "Bulbos" }
  ]
}
                    """)}))
    public CategoriaDto actualizar(@Parameter(example = "semillas") @PathVariable String id, @Valid @RequestBody CategoriaSolicitud solicitud) {
        return servicio.actualizar(id, solicitud);
    }

    @DeleteMapping("/api/v1/categorias/{id}")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    @Operation(summary = "Eliminar una categoria", description = "Solo administrador. No se permite si tiene productos.")
    @ApiResponse(responseCode = "204", description = "Categoria eliminada")
    @ApiResponse(responseCode = "403", description = "Perfil sin permiso")
    @ApiResponse(responseCode = "404", description = "No existe")
    @ApiResponse(responseCode = "409", description = "Tiene productos asociados")
    public ResponseEntity<Void> eliminar(@Parameter(examples = {
            @ExampleObject(name = "Sin productos", value = "semillas"),
            @ExampleObject(name = "Con productos (409)", value = "plantas")}) @PathVariable String id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/etiquetas")
    @Operation(summary = "Listar etiquetas", description = "Publico. Alimenta los filtros de la tienda.")
    @ApiResponse(responseCode = "200", description = "Listado de etiquetas")
    public List<EtiquetaDto> listarEtiquetas() {
        return servicio.listarEtiquetas();
    }
}
