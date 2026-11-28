package cl.botanik.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Datos para crear o actualizar una categoria. El id solo se usa al crear. */
public record CategoriaSolicitud(
        @Size(min = 2, max = 40, message = "El identificador debe tener entre 2 y 40 caracteres.")
        @Pattern(regexp = "^[a-z0-9-]+$", message = "El identificador solo admite minusculas, numeros y guiones.")
        String id,

        @NotBlank(message = "Ingresa el nombre de la categoria.")
        @Size(max = 60, message = "El nombre no puede superar los 60 caracteres.")
        String nombre,

        @Valid List<CategoriaDto.SubcategoriaDto> subcategorias) {
}
