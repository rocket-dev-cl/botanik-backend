package cl.botanik.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springdoc.webmvc.ui.SwaggerIndexPageTransformer;
import org.springdoc.webmvc.ui.SwaggerWelcomeCommon;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.resource.ResourceTransformerChain;
import org.springframework.web.servlet.resource.TransformedResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Swagger UI con el token aplicado automaticamente.
 *
 * Al ejecutar POST /api/v1/auth/login (o registro, o renovar) desde Swagger, la
 * respuesta trae el tokenAcceso. Un "responseInterceptor" de Swagger UI lo toma
 * y lo carga en Authorize: desde ese momento todas las solicitudes a endpoints
 * privados viajan con "Authorization: Bearer <token>", sin copiarlo a mano. Al
 * ejecutar logout, la autorizacion se borra.
 *
 * Como springdoc genera el archivo swagger-initializer.js, se extiende su
 * transformador y se inserta el interceptor en la configuracion de Swagger UI.
 */
@Configuration
public class SwaggerUiConfig {

    /** JavaScript que se agrega a la configuracion de Swagger UI. */
    static final String INTERCEPTOR = """
            responseInterceptor: function (respuesta) {
                try {
                  var url = respuesta.url || "";
                  var exito = respuesta.status >= 200 && respuesta.status < 300;
                  if (exito && /\\/api\\/v1\\/auth\\/(login|registro|renovar)$/.test(url)) {
                    var cuerpo = respuesta.body || JSON.parse(respuesta.text || "{}");
                    if (cuerpo && cuerpo.tokenAcceso) {
                      var esquema = window.ui.specSelectors.specJson()
                          .getIn(["components", "securitySchemes", "bearerAuth"]).toJS();
                      // "WithPersistOption": queda guardado y sobrevive a recargar la pagina.
                      window.ui.authActions.authorizeWithPersistOption(
                          { bearerAuth: { name: "bearerAuth", schema: esquema, value: cuerpo.tokenAcceso } });
                      console.info("Botanik: token aplicado para " + cuerpo.usuario.correo + " (" + cuerpo.usuario.tipo + ")");
                    }
                  } else if (exito && /\\/api\\/v1\\/auth\\/logout$/.test(url)) {
                    window.ui.authActions.logoutWithPersistOption(["bearerAuth"]);
                  }
                } catch (error) {
                  console.warn("Botanik: no se pudo aplicar el token", error);
                }
                return respuesta;
              },
            """;

    @Bean
    public SwaggerIndexPageTransformer indiceSwaggerConToken(SwaggerUiConfigProperties configuracion,
                                                             SwaggerUiOAuthProperties oauth,
                                                             SwaggerWelcomeCommon bienvenida,
                                                             ObjectMapperProvider mapeador) {
        return new IndiceSwaggerConToken(configuracion, oauth, bienvenida, mapeador);
    }

    static class IndiceSwaggerConToken extends SwaggerIndexPageTransformer {

        IndiceSwaggerConToken(SwaggerUiConfigProperties configuracion, SwaggerUiOAuthProperties oauth,
                              SwaggerWelcomeCommon bienvenida, ObjectMapperProvider mapeador) {
            super(configuracion, oauth, bienvenida, mapeador);
        }

        @Override
        public Resource transform(HttpServletRequest solicitud, Resource recurso, ResourceTransformerChain cadena)
                throws IOException {
            Resource transformado = super.transform(solicitud, recurso, cadena);
            if (!solicitud.getRequestURI().endsWith("swagger-initializer.js")) {
                return transformado;
            }
            String js = new String(transformado.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            String marca = "SwaggerUIBundle({";
            if (!js.contains(marca)) {
                return transformado;
            }
            String nuevo = js.replace(marca, marca + "\n    " + INTERCEPTOR);
            return new TransformedResource(recurso, nuevo.getBytes(StandardCharsets.UTF_8));
        }
    }
}
