package cl.botanik.servicio;

import cl.botanik.dto.ProductoDto;
import cl.botanik.dto.ProductoSolicitud;
import cl.botanik.excepcion.ConflictoException;
import cl.botanik.excepcion.RecursoNoEncontradoException;
import cl.botanik.excepcion.ReglaNegocioException;
import cl.botanik.modelo.Categoria;
import cl.botanik.modelo.Etiqueta;
import cl.botanik.modelo.Producto;
import cl.botanik.modelo.Subcategoria;
import cl.botanik.repositorio.CategoriaRepositorio;
import cl.botanik.repositorio.DetalleBoletaRepositorio;
import cl.botanik.repositorio.EtiquetaRepositorio;
import cl.botanik.repositorio.ProductoRepositorio;
import cl.botanik.repositorio.SubcategoriaRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Logica de negocio del catalogo.
 *
 * Los controladores no tocan repositorios: todo pasa por aca, donde estan las
 * reglas que los datos tienen que cumplir para entrar a la base. Las reglas de
 * formato (largos, minimos) ya las verifico Bean Validation en el DTO; aca van
 * las que necesitan consultar la base.
 */
@Service
@Transactional
public class ProductoServicio {

    private final ProductoRepositorio productos;
    private final CategoriaRepositorio categorias;
    private final SubcategoriaRepositorio subcategorias;
    private final EtiquetaRepositorio etiquetas;
    private final DetalleBoletaRepositorio detalles;

    public ProductoServicio(ProductoRepositorio productos, CategoriaRepositorio categorias,
                            SubcategoriaRepositorio subcategorias, EtiquetaRepositorio etiquetas,
                            DetalleBoletaRepositorio detalles) {
        this.productos = productos;
        this.categorias = categorias;
        this.subcategorias = subcategorias;
        this.etiquetas = etiquetas;
        this.detalles = detalles;
    }

    /* readOnly: Hibernate no revisa cambios al cerrar y MySQL puede optimizar la lectura. */
    @Transactional(readOnly = true)
    public List<ProductoDto> listar() {
        return productos.listarOrdenados().stream().map(ProductoDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public ProductoDto obtener(String codigo) {
        return ProductoDto.desde(buscar(codigo));
    }

    /** Productos con stock igual o menor a su stock critico (R.15). */
    @Transactional(readOnly = true)
    public List<ProductoDto> listarCriticos() {
        return productos.listarOrdenados().stream()
                .filter(Producto::enStockCritico)
                .map(ProductoDto::desde)
                .toList();
    }

    public ProductoDto crear(ProductoSolicitud solicitud) {
        if (solicitud.codigo() == null || solicitud.codigo().isBlank()) {
            throw new ReglaNegocioException("codigo", "Ingresa el codigo del producto.");
        }

        String codigo = solicitud.codigo().trim().toUpperCase();

        if (productos.existsById(codigo)) {
            throw new ConflictoException("codigo", "Ya existe un producto con el codigo " + codigo + ".");
        }

        Producto producto = new Producto(codigo);
        aplicar(producto, solicitud, true);
        return ProductoDto.desde(productos.save(producto));
    }

    public ProductoDto actualizar(String codigo, ProductoSolicitud solicitud) {
        Producto producto = buscar(codigo);
        aplicar(producto, solicitud, false);
        return ProductoDto.desde(producto);
    }

    /**
     * Las boletas que vendieron el producto no se tocan: conservan codigo,
     * nombre y precio congelados y solo pierden la referencia.
     */
    public void eliminar(String codigo) {
        Producto producto = buscar(codigo);
        detalles.soltarProducto(producto.getCodigo());
        productos.delete(producto);
    }

    Producto buscar(String codigo) {
        return productos.findById(codigo.trim().toUpperCase())
                .orElseThrow(() -> new RecursoNoEncontradoException("El producto " + codigo + " no existe."));
    }

    /** Copia la solicitud sobre la entidad validando las reglas que dependen de la base. */
    private void aplicar(Producto producto, ProductoSolicitud s, boolean nuevo) {
        if (s.precioOferta() != null && s.precioOferta().compareTo(s.precio()) >= 0) {
            throw new ReglaNegocioException("precioOferta", "El precio de oferta debe ser menor que el precio normal.");
        }

        Categoria categoria = categorias.findById(s.categoria())
                .orElseThrow(() -> new ReglaNegocioException("categoria", "La categoria seleccionada no existe."));

        // La subcategoria tiene que pertenecer a la categoria elegida.
        Subcategoria subcategoria = subcategorias.findByCategoriaIdAndClave(categoria.getId(), s.subcategoria())
                .orElseThrow(() -> new ReglaNegocioException("subcategoria",
                        "La subcategoria no pertenece a la categoria " + categoria.getNombre() + "."));

        producto.setNombre(s.nombre().trim());
        producto.setDescripcion(s.descripcion() == null ? null : s.descripcion().trim());
        producto.setPrecio(s.precio());
        producto.setPrecioOferta(s.precioOferta());
        producto.setStock(s.stock());
        producto.setStockCritico(s.stockCritico());
        producto.setCategoria(categoria);
        producto.setSubcategoria(subcategoria);
        producto.setEtiquetas(resolverEtiquetas(s.etiquetas(), categoria));
        producto.setDestacado(Boolean.TRUE.equals(s.destacado()));
        producto.setImagen(s.imagen() == null || s.imagen().isBlank() ? null : s.imagen().trim());

        // Al editar, si no se envia la galeria se conserva la que habia.
        if (s.imagenes() != null) {
            producto.setImagenes(s.imagenes());
        } else if (nuevo && producto.getImagen() != null) {
            producto.setImagenes(List.of(producto.getImagen()));
        }
    }

    /** Las etiquetas son un listado cerrado y cada una pertenece a una categoria. */
    private List<Etiqueta> resolverEtiquetas(List<String> ids, Categoria categoria) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        List<Etiqueta> resultado = new ArrayList<>();

        for (String id : ids.stream().distinct().toList()) {
            Etiqueta etiqueta = etiquetas.findById(id)
                    .orElseThrow(() -> new ReglaNegocioException("etiquetas", "La etiqueta " + id + " no existe."));

            if (!etiqueta.getCategoria().getId().equals(categoria.getId())) {
                throw new ReglaNegocioException("etiquetas",
                        "La etiqueta " + etiqueta.getNombre() + " no corresponde a la categoria " + categoria.getNombre() + ".");
            }
            resultado.add(etiqueta);
        }
        return resultado;
    }
}
