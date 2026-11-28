package cl.botanik.repositorio;

import cl.botanik.modelo.Region;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegionRepositorio extends JpaRepository<Region, String> {

    List<Region> findAllByOrderByOrdenAsc();
}
