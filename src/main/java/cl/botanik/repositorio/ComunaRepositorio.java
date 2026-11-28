package cl.botanik.repositorio;

import cl.botanik.modelo.Comuna;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComunaRepositorio extends JpaRepository<Comuna, String> {
}
