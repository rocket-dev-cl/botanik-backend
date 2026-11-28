package cl.botanik.repositorio;

import cl.botanik.modelo.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoRepositorio extends JpaRepository<Producto, String> {

    /** Orden del catalogo: por categoria (Plantas primero) y dentro de ella por codigo. */
    @Query("select p from Producto p order by p.categoria.orden, p.codigo")
    List<Producto> listarOrdenados();

    boolean existsByCategoriaId(String categoriaId);

    boolean existsBySubcategoriaId(Long subcategoriaId);

    /**
     * Lee el producto bloqueando su fila hasta que termine la transaccion.
     * Si dos clientes compran la ultima unidad al mismo tiempo, el segundo
     * espera al primero y ve el stock ya descontado: no hay sobreventa.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.codigo = :codigo")
    Optional<Producto> buscarParaVenta(@Param("codigo") String codigo);
}
