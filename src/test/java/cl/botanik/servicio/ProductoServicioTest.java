package cl.botanik.servicio;

import cl.botanik.dto.ProductoSolicitud;
import cl.botanik.excepcion.ConflictoException;
import cl.botanik.excepcion.ReglaNegocioException;
import cl.botanik.modelo.Categoria;
import cl.botanik.repositorio.CategoriaRepositorio;
import cl.botanik.repositorio.DetalleBoletaRepositorio;
import cl.botanik.repositorio.EtiquetaRepositorio;
import cl.botanik.repositorio.ProductoRepositorio;
import cl.botanik.repositorio.SubcategoriaRepositorio;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductoServicioTest {

    @Mock
    private ProductoRepositorio productos;
    @Mock
    private CategoriaRepositorio categorias;
    @Mock
    private SubcategoriaRepositorio subcategorias;
    @Mock
    private EtiquetaRepositorio etiquetas;
    @Mock
    private DetalleBoletaRepositorio detalles;

    @InjectMocks
    private ProductoServicio servicio;

    private static ProductoSolicitud solicitud(String codigo, int precio, Integer oferta, String subcategoria) {
        return new ProductoSolicitud(codigo, "Ficus lyrata", null, BigDecimal.valueOf(precio),
                oferta == null ? null : BigDecimal.valueOf(oferta), 5, 2, "plantas", subcategoria,
                List.of(), false, null, null);
    }

    @Test
    @DisplayName("no permite crear un codigo que ya existe")
    void codigoDuplicado() {
        when(productos.existsById("PL-001")).thenReturn(true);

        ConflictoException error = assertThrows(ConflictoException.class,
                () -> servicio.crear(solicitud("pl-001", 1000, null, "interior")));

        assertEquals("Ya existe un producto con el codigo PL-001.", error.getMessage());
        verify(productos, never()).save(any());
    }

    @Test
    @DisplayName("el precio de oferta tiene que ser menor al normal")
    void ofertaMayorAlPrecio() {
        when(productos.existsById("PL-900")).thenReturn(false);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> servicio.crear(solicitud("PL-900", 1000, 1000, "interior")));

        assertEquals("precioOferta", error.getCampo());
    }

    @Test
    @DisplayName("la subcategoria tiene que pertenecer a la categoria")
    void subcategoriaAjena() {
        when(productos.existsById("PL-900")).thenReturn(false);
        when(categorias.findById("plantas")).thenReturn(Optional.of(new Categoria("plantas", "Plantas", 1)));
        when(subcategorias.findByCategoriaIdAndClave("plantas", "poda")).thenReturn(Optional.empty());

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> servicio.crear(solicitud("PL-900", 1000, null, "poda")));

        assertEquals("subcategoria", error.getCampo());
    }
}
