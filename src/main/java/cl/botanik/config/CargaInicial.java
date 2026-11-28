package cl.botanik.config;

import cl.botanik.modelo.Boleta;
import cl.botanik.modelo.Categoria;
import cl.botanik.modelo.Comuna;
import cl.botanik.modelo.DetalleBoleta;
import cl.botanik.modelo.EstadoBoleta;
import cl.botanik.modelo.Etiqueta;
import cl.botanik.modelo.Producto;
import cl.botanik.modelo.Region;
import cl.botanik.modelo.Rol;
import cl.botanik.modelo.Subcategoria;
import cl.botanik.modelo.Usuario;
import cl.botanik.repositorio.BoletaRepositorio;
import cl.botanik.repositorio.CategoriaRepositorio;
import cl.botanik.repositorio.ComunaRepositorio;
import cl.botanik.repositorio.EtiquetaRepositorio;
import cl.botanik.repositorio.ProductoRepositorio;
import cl.botanik.repositorio.RegionRepositorio;
import cl.botanik.repositorio.UsuarioRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Carga los datos de partida la primera vez que arranca la API, cuando la base
 * esta vacia. En los arranques siguientes no hace nada.
 *
 * Los JSON de src/main/resources/datos/ se generaron a partir de los arreglos
 * que el frontend tenia en src/data/ en la entrega 2: el catalogo, los usuarios
 * y las ordenes son exactamente los mismos, ahora persistidos en MySQL.
 *
 * Todos los usuarios de prueba quedan con la contrasena CONTRASENA_PRUEBA,
 * guardada como hash BCrypt.
 */
@Component
public class CargaInicial implements CommandLineRunner {

    public static final String CONTRASENA_PRUEBA = "botanik123";

    private static final Logger LOG = LoggerFactory.getLogger(CargaInicial.class);

    // Forma de cada registro en los JSON.
    record SubcategoriaJson(String id, String nombre) { }
    record CategoriaJson(String id, String nombre, List<SubcategoriaJson> subcategorias) { }
    record EtiquetaJson(String id, String nombre, String categoria, String eje) { }
    record ComunaJson(String id, String nombre) { }
    record RegionJson(String id, String nombre, List<ComunaJson> comunas) { }
    record ProductoJson(String codigo, String nombre, String descripcion, BigDecimal precio, BigDecimal precioOferta,
                        Integer stock, Integer stockCritico, String categoria, String subcategoria,
                        List<String> etiquetas, boolean destacado, String imagen, List<String> imagenes) { }
    record UsuarioJson(String run, String nombre, String apellidos, String correo, LocalDate fechaNacimiento,
                       String tipo, String region, String comuna, String direccion) { }
    record LineaJson(String codigo, String nombre, BigDecimal precio, Integer cantidad) { }
    record BoletaJson(String numero, LocalDate fecha, String clienteRun, String clienteNombre, String clienteCorreo,
                      String region, String comuna, String direccion, String estado, String cupon,
                      BigDecimal subtotal, BigDecimal descuento, BigDecimal total, List<LineaJson> lineas) { }

    private final ObjectMapper json;
    private final PasswordEncoder codificador;
    private final CategoriaRepositorio categorias;
    private final EtiquetaRepositorio etiquetas;
    private final RegionRepositorio regiones;
    private final ComunaRepositorio comunas;
    private final ProductoRepositorio productos;
    private final UsuarioRepositorio usuarios;
    private final BoletaRepositorio boletas;

    public CargaInicial(ObjectMapper json, PasswordEncoder codificador, CategoriaRepositorio categorias,
                        EtiquetaRepositorio etiquetas, RegionRepositorio regiones, ComunaRepositorio comunas,
                        ProductoRepositorio productos, UsuarioRepositorio usuarios, BoletaRepositorio boletas) {
        this.json = json;
        this.codificador = codificador;
        this.categorias = categorias;
        this.etiquetas = etiquetas;
        this.regiones = regiones;
        this.comunas = comunas;
        this.productos = productos;
        this.usuarios = usuarios;
        this.boletas = boletas;
    }

    @Override
    @Transactional
    public void run(String... args) throws IOException {
        if (categorias.count() > 0) {
            LOG.info("La base ya tiene datos: se omite la carga inicial.");
            return;
        }

        Map<String, Categoria> mapaCategorias = cargarCategorias();
        Map<String, Etiqueta> mapaEtiquetas = cargarEtiquetas(mapaCategorias);
        Map<String, Comuna> mapaComunas = cargarRegiones();
        Map<String, Producto> mapaProductos = cargarProductos(mapaCategorias, mapaEtiquetas);
        Map<String, Usuario> mapaUsuarios = cargarUsuarios(mapaComunas);
        cargarBoletas(mapaComunas, mapaProductos, mapaUsuarios);

        LOG.info("Carga inicial lista: {} productos, {} usuarios, {} boletas.",
                mapaProductos.size(), mapaUsuarios.size(), boletas.count());
    }

    private Map<String, Categoria> cargarCategorias() throws IOException {
        Map<String, Categoria> mapa = new HashMap<>();
        int orden = 1;
        for (CategoriaJson c : leer("categorias.json", new TypeReference<List<CategoriaJson>>() { })) {
            Categoria categoria = new Categoria(c.id(), c.nombre(), orden++);
            c.subcategorias().forEach(sub -> categoria.agregarSubcategoria(sub.id(), sub.nombre()));
            mapa.put(c.id(), categorias.save(categoria));
        }
        return mapa;
    }

    private Map<String, Etiqueta> cargarEtiquetas(Map<String, Categoria> mapaCategorias) throws IOException {
        Map<String, Etiqueta> mapa = new HashMap<>();
        int orden = 1;
        for (EtiquetaJson e : leer("etiquetas.json", new TypeReference<List<EtiquetaJson>>() { })) {
            Etiqueta etiqueta = new Etiqueta(e.id(), e.nombre(), e.eje(), orden++, mapaCategorias.get(e.categoria()));
            mapa.put(e.id(), etiquetas.save(etiqueta));
        }
        return mapa;
    }

    private Map<String, Comuna> cargarRegiones() throws IOException {
        Map<String, Comuna> mapa = new HashMap<>();
        int ordenRegion = 1;
        for (RegionJson r : leer("regiones.json", new TypeReference<List<RegionJson>>() { })) {
            Region region = regiones.save(new Region(r.id(), r.nombre(), ordenRegion++));
            int ordenComuna = 1;
            for (ComunaJson c : r.comunas()) {
                mapa.put(c.id(), comunas.save(new Comuna(c.id(), c.nombre(), ordenComuna++, region)));
            }
        }
        return mapa;
    }

    private Map<String, Producto> cargarProductos(Map<String, Categoria> mapaCategorias,
                                                  Map<String, Etiqueta> mapaEtiquetas) throws IOException {
        Map<String, Producto> mapa = new HashMap<>();
        for (ProductoJson p : leer("productos.json", new TypeReference<List<ProductoJson>>() { })) {
            Categoria categoria = mapaCategorias.get(p.categoria());
            Subcategoria subcategoria = categoria.getSubcategorias().stream()
                    .filter(sub -> sub.getClave().equals(p.subcategoria()))
                    .findFirst()
                    .orElseThrow();

            Producto producto = new Producto(p.codigo());
            producto.setNombre(p.nombre());
            producto.setDescripcion(p.descripcion());
            producto.setPrecio(p.precio());
            producto.setPrecioOferta(p.precioOferta());
            producto.setStock(p.stock());
            producto.setStockCritico(p.stockCritico());
            producto.setCategoria(categoria);
            producto.setSubcategoria(subcategoria);
            producto.setDestacado(p.destacado());
            producto.setImagen(p.imagen());
            producto.setImagenes(p.imagenes() == null ? List.of() : p.imagenes());

            List<Etiqueta> lista = new ArrayList<>();
            if (p.etiquetas() != null) {
                p.etiquetas().forEach(id -> lista.add(mapaEtiquetas.get(id)));
            }
            producto.setEtiquetas(lista);

            mapa.put(p.codigo(), productos.save(producto));
        }
        return mapa;
    }

    private Map<String, Usuario> cargarUsuarios(Map<String, Comuna> mapaComunas) throws IOException {
        Map<String, Usuario> mapa = new HashMap<>();
        for (UsuarioJson u : leer("usuarios.json", new TypeReference<List<UsuarioJson>>() { })) {
            Usuario usuario = new Usuario(u.run());
            usuario.setNombre(u.nombre());
            usuario.setApellidos(u.apellidos());
            usuario.setCorreo(u.correo());
            // Un hash por usuario: BCrypt usa una sal distinta cada vez, asi dos
            // usuarios con la misma contrasena no quedan con el mismo hash.
            usuario.setContrasena(codificador.encode(CONTRASENA_PRUEBA));
            usuario.setFechaNacimiento(u.fechaNacimiento());
            usuario.setRol(Rol.desdeClave(u.tipo()));
            usuario.setComuna(mapaComunas.get(u.comuna()));
            usuario.setDireccion(u.direccion());
            mapa.put(u.run(), usuarios.save(usuario));
        }
        return mapa;
    }

    /** Las boletas se insertan en orden: el id 1 es ORD-1001, asi el correlativo sigue en ORD-1013. */
    private void cargarBoletas(Map<String, Comuna> mapaComunas, Map<String, Producto> mapaProductos,
                               Map<String, Usuario> mapaUsuarios) throws IOException {
        for (BoletaJson b : leer("boletas.json", new TypeReference<List<BoletaJson>>() { })) {
            Boleta boleta = new Boleta();
            boleta.setFecha(b.fecha());
            boleta.setUsuario(mapaUsuarios.get(b.clienteRun()));
            boleta.setClienteNombre(b.clienteNombre());
            boleta.setClienteCorreo(b.clienteCorreo());
            boleta.setComuna(mapaComunas.get(b.comuna()));
            boleta.setDireccion(b.direccion());
            boleta.setEstado(EstadoBoleta.desdeClave(b.estado()));
            boleta.setCupon(b.cupon());
            boleta.setSubtotal(b.subtotal());
            boleta.setDescuento(b.descuento());
            boleta.setTotal(b.total());
            b.lineas().forEach(l -> boleta.agregarDetalle(
                    new DetalleBoleta(mapaProductos.get(l.codigo()), l.codigo(), l.nombre(), l.precio(), l.cantidad())));
            boletas.saveAndFlush(boleta);
            boleta.asignarNumeroDesdeId();
        }
    }

    private <T> T leer(String archivo, TypeReference<T> tipo) throws IOException {
        try (InputStream entrada = new ClassPathResource("datos/" + archivo).getInputStream()) {
            return json.readValue(entrada, tipo);
        }
    }
}
