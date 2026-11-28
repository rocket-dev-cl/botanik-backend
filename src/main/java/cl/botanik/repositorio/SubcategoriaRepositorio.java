package cl.botanik.repositorio;

import cl.botanik.modelo.Subcategoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SubcategoriaRepositorio extends JpaRepository<Subcategoria, Long> {

    Optional<Subcategoria> findByCategoriaIdAndClave(String categoriaId, String clave);
}
