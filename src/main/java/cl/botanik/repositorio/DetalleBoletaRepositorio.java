package cl.botanik.repositorio;

import cl.botanik.modelo.DetalleBoleta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DetalleBoletaRepositorio extends JpaRepository<DetalleBoleta, Long> {

    /** Al eliminar un producto las lineas vendidas se conservan, sin la referencia. */
    @Modifying
    @Query("update DetalleBoleta d set d.producto = null where d.producto.codigo = :codigo")
    int soltarProducto(@Param("codigo") String codigo);
}
