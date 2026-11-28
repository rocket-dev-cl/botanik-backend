package cl.botanik.servicio;

import cl.botanik.dto.CategoriaDto;
import cl.botanik.dto.CategoriaSolicitud;
import cl.botanik.dto.EtiquetaDto;
import cl.botanik.excepcion.ConflictoException;
import cl.botanik.excepcion.RecursoNoEncontradoException;
import cl.botanik.excepcion.ReglaNegocioException;
import cl.botanik.modelo.Categoria;
import cl.botanik.modelo.Subcategoria;
import cl.botanik.repositorio.CategoriaRepositorio;
import cl.botanik.repositorio.EtiquetaRepositorio;
import cl.botanik.repositorio.ProductoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Logica de negocio de la taxonomia: categorias, subcategorias y etiquetas. */
@Service
@Transactional
public class CategoriaServicio {

    private final CategoriaRepositorio categorias;
    private final EtiquetaRepositorio etiquetas;
    private final ProductoRepositorio productos;

    public CategoriaServicio(CategoriaRepositorio categorias, EtiquetaRepositorio etiquetas,
                             ProductoRepositorio productos) {
        this.categorias = categorias;
        this.etiquetas = etiquetas;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<CategoriaDto> listar() {
        return categorias.findAllByOrderByOrdenAsc().stream().map(CategoriaDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public CategoriaDto obtener(String id) {
        return CategoriaDto.desde(buscar(id));
    }

    @Transactional(readOnly = true)
    public List<EtiquetaDto> listarEtiquetas() {
        return etiquetas.findAllByOrderByOrdenAsc().stream()
                .map(EtiquetaDto::desde)
                .toList();
    }

    public CategoriaDto crear(CategoriaSolicitud s) {
        if (s.id() == null || s.id().isBlank()) {
            throw new ReglaNegocioException("id", "Ingresa el identificador de la categoria.");
        }
        if (categorias.existsById(s.id())) {
            throw new ConflictoException("nombre", "Ya existe una categoria con el identificador " + s.id() + ".");
        }

        Categoria categoria = new Categoria(s.id(), s.nombre().trim(), categorias.mayorOrden() + 1);
        sincronizarSubcategorias(categoria, s.subcategorias());
        return CategoriaDto.desde(categorias.save(categoria));
    }

    public CategoriaDto actualizar(String id, CategoriaSolicitud s) {
        Categoria categoria = buscar(id);
        categoria.setNombre(s.nombre().trim());
        sincronizarSubcategorias(categoria, s.subcategorias());
        return CategoriaDto.desde(categoria);
    }

    /** Una categoria con productos no se elimina: dejaria productos huerfanos. */
    public void eliminar(String id) {
        Categoria categoria = buscar(id);

        if (productos.existsByCategoriaId(id)) {
            throw new ConflictoException("No se puede eliminar: hay productos en esa categoria.");
        }

        etiquetas.eliminarDeCategoria(id);
        categorias.delete(categoria);
    }

    private Categoria buscar(String id) {
        return categorias.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La categoria " + id + " no existe."));
    }

    /**
     * Deja las subcategorias de la categoria igual a la lista recibida:
     * actualiza el nombre de las que siguen, agrega las nuevas y quita las que
     * ya no vienen. Una subcategoria con productos no se puede quitar.
     */
    private void sincronizarSubcategorias(Categoria categoria, List<CategoriaDto.SubcategoriaDto> recibidas) {
        List<CategoriaDto.SubcategoriaDto> lista = recibidas == null ? List.of() : recibidas;
        Map<String, CategoriaDto.SubcategoriaDto> porClave = lista.stream()
                .collect(Collectors.toMap(CategoriaDto.SubcategoriaDto::id, Function.identity(), (a, b) -> a));

        List<Subcategoria> quitadas = categoria.getSubcategorias().stream()
                .filter(sub -> !porClave.containsKey(sub.getClave()))
                .toList();

        for (Subcategoria sub : quitadas) {
            if (sub.getId() != null && productos.existsBySubcategoriaId(sub.getId())) {
                throw new ConflictoException("No se puede quitar la subcategoria " + sub.getNombre()
                        + ": tiene productos asociados.");
            }
        }
        categoria.getSubcategorias().removeAll(quitadas);

        Map<String, Subcategoria> actuales = categoria.getSubcategorias().stream()
                .collect(Collectors.toMap(Subcategoria::getClave, Function.identity()));

        for (CategoriaDto.SubcategoriaDto sub : porClave.values()) {
            Subcategoria existente = actuales.get(sub.id());
            if (existente != null) {
                existente.setNombre(sub.nombre().trim());
            } else {
                categoria.agregarSubcategoria(sub.id(), sub.nombre().trim());
            }
        }
    }
}
