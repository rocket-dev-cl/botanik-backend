package cl.botanik.dto;

import cl.botanik.modelo.Categoria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Categoria con sus subcategorias, con la forma de src/data/categorias.js. */
public record CategoriaDto(String id, String nombre, List<SubcategoriaDto> subcategorias) {

    /** En el JSON la subcategoria se identifica por su clave ("interior"). */
    public record SubcategoriaDto(
            @NotBlank(message = "La subcategoria necesita un identificador.")
            @Size(max = 40, message = "El identificador no puede superar los 40 caracteres.")
            String id,

            @NotBlank(message = "La subcategoria necesita un nombre.")
            @Size(max = 60, message = "El nombre no puede superar los 60 caracteres.")
            String nombre) {
    }

    public static CategoriaDto desde(Categoria c) {
        return new CategoriaDto(c.getId(), c.getNombre(),
                c.getSubcategorias().stream()
                        .map(sub -> new SubcategoriaDto(sub.getClave(), sub.getNombre()))
                        .toList());
    }
}
