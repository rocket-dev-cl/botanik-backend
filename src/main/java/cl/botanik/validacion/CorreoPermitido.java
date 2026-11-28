package cl.botanik.validacion;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;

/**
 * Correo con formato valido y de un dominio permitido por el cliente:
 * @duoc.cl, @profesor.duoc.cl o @gmail.com.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CorreoPermitido.Validador.class)
public @interface CorreoPermitido {

    List<String> DOMINIOS = List.of("@duoc.cl", "@profesor.duoc.cl", "@gmail.com");

    String message() default "Ese dominio no esta permitido. Usa @duoc.cl, @profesor.duoc.cl o @gmail.com.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<CorreoPermitido, String> {

        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            if (valor == null || valor.isBlank()) {
                return true;
            }
            String limpio = valor.trim().toLowerCase();

            if (!limpio.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                contexto.disableDefaultConstraintViolation();
                contexto.buildConstraintViolationWithTemplate("El formato del correo no es valido.")
                        .addConstraintViolation();
                return false;
            }
            return DOMINIOS.stream().anyMatch(limpio::endsWith);
        }
    }
}
