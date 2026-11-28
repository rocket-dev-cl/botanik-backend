package cl.botanik.repositorio;

import cl.botanik.modelo.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CategoriaRepositorio extends JpaRepository<Categoria, String> {

    List<Categoria> findAllByOrderByOrdenAsc();

    @Query("select coalesce(max(c.orden), 0) from Categoria c")
    int mayorOrden();
}
