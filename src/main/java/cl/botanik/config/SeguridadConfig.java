package cl.botanik.config;

import cl.botanik.seguridad.FiltroJwt;
import cl.botanik.seguridad.JwtServicio;
import cl.botanik.seguridad.RespuestasSeguridad;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Configuracion de Spring Security.
 *
 * La API es "sin estado" (STATELESS): no hay sesion de servidor ni cookie de
 * sesion. Cada solicitud trae su JWT y FiltroJwt la autentica.
 *
 * El control de acceso tiene dos capas:
 *   1. Aqui, por ruta y metodo HTTP: que roles pueden llamar a cada endpoint.
 *   2. En los controladores con @PreAuthorize, para reglas que dependen del
 *      dato (un cliente puede ver SU perfil, no el de otro).
 *
 * Las reglas se evaluan en orden y gana la primera que coincide; por eso las
 * mas especificas van primero.
 */
@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    private static final String API = "/api/v1";
    private static final String ADMIN = "ADMINISTRADOR";
    private static final String VENDEDOR = "VENDEDOR";

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, JwtServicio jwtServicio,
                                               RespuestasSeguridad respuestas) throws Exception {
        FiltroJwt filtroJwt = new FiltroJwt(jwtServicio, respuestas);

        http
                // CSRF ataca sesiones basadas en cookie. El token de acceso viaja en una
                // cabecera que el navegador no agrega solo, y la cookie de renovacion es
                // SameSite=Strict: un sitio ajeno no puede usarla.
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> { })
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(respuestas)
                        .accessDeniedHandler(respuestas))
                .authorizeHttpRequests(reglas -> reglas
                        // Documentacion
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()

                        // Autenticacion
                        .requestMatchers(HttpMethod.POST, API + "/auth/login", API + "/auth/registro",
                                API + "/auth/renovar", API + "/auth/logout").permitAll()

                        // Catalogo: lectura publica, salvo el reporte de stock critico
                        .requestMatchers(HttpMethod.GET, API + "/productos/criticos").hasAnyRole(ADMIN, VENDEDOR)
                        .requestMatchers(HttpMethod.GET, API + "/productos/**", API + "/categorias/**",
                                API + "/etiquetas/**", API + "/regiones/**").permitAll()
                        // Catalogo: escritura solo del administrador
                        .requestMatchers(API + "/productos/**", API + "/categorias/**").hasRole(ADMIN)

                        // Boletas: cualquiera compra (tambien un invitado); administrador y
                        // vendedor ven el historial; solo el administrador cambia el estado
                        .requestMatchers(HttpMethod.POST, API + "/boletas").permitAll()
                        .requestMatchers(HttpMethod.GET, API + "/boletas/**").hasAnyRole(ADMIN, VENDEDOR)
                        .requestMatchers(API + "/boletas/**").hasRole(ADMIN)

                        // Usuarios: con sesion; el detalle lo decide @PreAuthorize
                        .requestMatchers(API + "/usuarios/**").authenticated()

                        .anyRequest().authenticated())
                .addFilterBefore(filtroJwt, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager gestorAutenticacion(AuthenticationConfiguration configuracion) throws Exception {
        return configuracion.getAuthenticationManager();
    }

    /**
     * CORS: el navegador bloquea las llamadas de un origen (localhost:5173) a otro
     * (localhost:8080) salvo que el servidor las autorice. Se autorizan solo los
     * origenes del frontend, y con credenciales para que viaje la cookie de renovacion.
     */
    @Bean
    public CorsConfigurationSource origenesPermitidos(@Value("${botanik.cors.origenes}") List<String> origenes) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origenes);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setAllowCredentials(true);
        cors.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/api/**", cors);
        return fuente;
    }
}
