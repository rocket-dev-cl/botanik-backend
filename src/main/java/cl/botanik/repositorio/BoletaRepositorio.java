package cl.botanik.repositorio;

import cl.botanik.modelo.Boleta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BoletaRepositorio extends JpaRepository<Boleta, Long> {

    Optional<Boleta> findByNumero(String numero);

    List<Boleta> findAllByOrderByIdDesc();

    List<Boleta> findByUsuarioRunOrderByIdDesc(String run);

    /** Al eliminar un usuario sus boletas se conservan, sin la referencia. */
    @Modifying
    @Query("update Boleta b set b.usuario = null where b.usuario.run = :run")
    int soltarUsuario(@Param("run") String run);
}
