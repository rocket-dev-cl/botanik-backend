package cl.botanik.repositorio;

import cl.botanik.modelo.Etiqueta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EtiquetaRepositorio extends JpaRepository<Etiqueta, String> {

    List<Etiqueta> findAllByOrderByOrdenAsc();

    @Modifying
    @Query("delete from Etiqueta e where e.categoria.id = :categoriaId")
    int eliminarDeCategoria(@Param("categoriaId") String categoriaId);
}
