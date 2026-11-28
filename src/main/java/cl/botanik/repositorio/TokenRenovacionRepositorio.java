package cl.botanik.repositorio;

import cl.botanik.modelo.TokenRenovacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface TokenRenovacionRepositorio extends JpaRepository<TokenRenovacion, Long> {

    Optional<TokenRenovacion> findByHashToken(String hashToken);

    /** Revoca todas las sesiones abiertas de un usuario. */
    @Modifying
    @Query("update TokenRenovacion t set t.revocado = true, t.revocadoEn = :ahora "
            + "where t.usuario.run = :run and t.revocado = false")
    int revocarTodos(@Param("run") String run, @Param("ahora") Instant ahora);

    @Modifying
    @Query("delete from TokenRenovacion t where t.usuario.run = :run")
    int eliminarDeUsuario(@Param("run") String run);
}
