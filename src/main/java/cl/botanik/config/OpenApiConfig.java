package cl.botanik.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Documentacion OpenAPI 3 que muestra Swagger UI en /swagger-ui.html.
 *
 * Declara el esquema "bearerAuth": en Swagger aparece el boton Authorize, se
 * pega el token del login y las llamadas a endpoints privados lo incluyen.
 */
@Configuration
public class OpenApiConfig {

    public static final String ESQUEMA_JWT = "bearerAuth";
    private static final String ESQUEMA_ERROR = "ErrorRespuesta";

    @Bean
    public OpenAPI documentacionApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Botanik API")
                        .version("v1")
                        .description("""
                                API REST de la tienda Botanik: catalogo, usuarios, boletas y autenticacion.

                                Como probar un endpoint privado:
                                1. Autenticacion > POST /api/v1/auth/login: elegir el ejemplo del perfil y Execute.
                                2. Copiar el tokenAcceso de la respuesta.
                                3. Boton Authorize, pegar el token y confirmar.

                                Cada endpoint trae ejemplos listos para ejecutar, tambien los casos de error
                                (400, 401, 403, 404 y 409). Los que modifican datos se pueden encadenar:
                                crear PL-900, actualizarlo y eliminarlo.

                                Cuentas de prueba (contrasena botanik123):
                                camila.rojas@profesor.duoc.cl (administrador),
                                v.cortes@duoc.cl (vendedor), josefa.navarro@gmail.com (cliente)."""))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Token de acceso obtenido en /api/v1/auth/login")));
    }

    /**
     * Por defecto springdoc documenta todas las respuestas de un endpoint con el
     * tipo que devuelve el metodo, tambien los 401 o 409. Aca cada respuesta de
     * error (4xx y 5xx) pasa a mostrar la forma real de los errores de la API.
     */
    @Bean
    public OpenApiCustomizer respuestasDeError() {
        return api -> {
            api.getComponents().addSchemas(ESQUEMA_ERROR, esquemaError());
            Content contenido = new Content().addMediaType("application/json",
                    new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + ESQUEMA_ERROR)));

            api.getPaths().values().forEach(ruta -> ruta.readOperations().forEach(operacion -> {
                // Todo endpoint que exige token puede responder 401: se documenta siempre.
                boolean privado = operacion.getSecurity() != null && !operacion.getSecurity().isEmpty();
                if (privado && operacion.getResponses() != null && !operacion.getResponses().containsKey("401")) {
                    operacion.getResponses().addApiResponse("401",
                            new ApiResponse().description("Sin sesion, token vencido o invalido"));
                }
                if (operacion.getResponses() != null) {
                    operacion.getResponses().forEach((codigo, respuesta) -> {
                        if (codigo.startsWith("4") || codigo.startsWith("5")) {
                            respuesta.setContent(contenido);
                        }
                    });
                }
            }));
        };
    }

    /**
     * Orden de las secciones en Swagger: el de una demostracion (primero el login).
     * springdoc junta las secciones de cada controlador con repetidos; aca queda
     * una sola por nombre, con su descripcion, en el orden indicado.
     */
    @Bean
    public OpenApiCustomizer ordenDeSecciones() {
        return api -> {
            Map<String, Tag> porNombre = new LinkedHashMap<>();
            if (api.getTags() != null) {
                api.getTags().forEach(tag -> porNombre.merge(tag.getName(), tag,
                        (actual, otro) -> actual.getDescription() != null ? actual : otro));
            }
            List<Tag> ordenadas = new ArrayList<>();
            ORDEN_SECCIONES.stream().filter(porNombre::containsKey).forEach(n -> ordenadas.add(porNombre.remove(n)));
            ordenadas.addAll(porNombre.values());
            api.setTags(ordenadas);
        };
    }

    private static final List<String> ORDEN_SECCIONES =
            List.of("Autenticacion", "Productos", "Categorias", "Regiones", "Usuarios", "Boletas");

    /**
     * springdoc nombra cada operacion con el nombre del metodo y numera los
     * repetidos (crear, crear_1, crear_2...). Aca se antepone la seccion:
     * productosCrear, boletasListar. Asi los enlaces de Swagger se leen solos.
     */
    @Bean
    public OpenApiCustomizer nombresDeOperacion() {
        return api -> api.getPaths().values().forEach(ruta -> ruta.readOperations().forEach(operacion -> {
            String base = operacion.getOperationId().replaceAll("_\\d+$", "");
            String seccion = operacion.getTags().get(0).toLowerCase();
            if (!base.toLowerCase().startsWith(seccion)) {
                operacion.setOperationId(seccion + Character.toUpperCase(base.charAt(0)) + base.substring(1));
            }
        }));
    }

    private static Schema<?> esquemaError() {
        return new ObjectSchema()
                .description("Forma unica de todos los errores de la API")
                .addProperty("estado", new IntegerSchema().example(400))
                .addProperty("error", new StringSchema().example("Bad Request"))
                .addProperty("mensaje", new StringSchema().example("Revisa los datos ingresados."))
                .addProperty("errores", new MapSchema()
                        .additionalProperties(new StringSchema())
                        .description("Mensaje por campo, solo cuando el error se origina en un dato")
                        .example(Map.of("nombre", "Ingresa el nombre del producto.")))
                .addProperty("ruta", new StringSchema().example("/api/v1/productos"))
                .addProperty("fecha", new StringSchema().format("date-time"));
    }
}
