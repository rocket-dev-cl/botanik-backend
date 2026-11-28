package cl.botanik;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Botanik API. Arquitectura en capas:
 *
 *   controlador  recibe la solicitud HTTP, valida el DTO y responde JSON
 *   servicio     reglas de negocio y transacciones
 *   repositorio  acceso a MySQL con Spring Data JPA
 *   modelo       entidades JPA = tablas de la base
 *
 * Cada capa solo conoce a la de abajo: un controlador nunca usa un repositorio.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class BotanikBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(BotanikBackendApplication.class, args);
    }
}
