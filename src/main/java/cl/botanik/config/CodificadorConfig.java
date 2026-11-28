package cl.botanik.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Codificador de contrasenas.
 *
 * BCrypt genera un hash con sal aleatoria y es lento a proposito (10 rondas por
 * defecto): calcular millones de intentos para adivinar una contrasena toma
 * demasiado tiempo. Lo usan la carga inicial, el registro y el login.
 */
@Configuration
public class CodificadorConfig {

    @Bean
    public PasswordEncoder codificadorContrasenas() {
        return new BCryptPasswordEncoder();
    }
}
