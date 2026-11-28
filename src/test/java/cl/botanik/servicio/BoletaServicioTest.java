package cl.botanik.servicio;

import cl.botanik.dto.BoletaDto;
import cl.botanik.dto.BoletaSolicitud;
import cl.botanik.excepcion.ConflictoException;
import cl.botanik.excepcion.ReglaNegocioException;
import cl.botanik.modelo.Boleta;
import cl.botanik.modelo.Comuna;
import cl.botanik.modelo.DetalleBoleta;
import cl.botanik.modelo.EstadoBoleta;
import cl.botanik.modelo.Producto;
import cl.botanik.modelo.Region;
import cl.botanik.repositorio.BoletaRepositorio;
import cl.botanik.repositorio.ProductoRepositorio;
import cl.botanik.repositorio.UsuarioRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de la logica de ventas. Los repositorios son mocks de
 * Mockito: se prueba la regla de negocio aislada, sin base de datos.
 */
@ExtendWith(MockitoExtension.class)
class BoletaServicioTest {

    @Mock
    private BoletaRepositorio boletas;
    @Mock
    private ProductoRepositorio productos;
    @Mock
    private UsuarioRepositorio usuarios;
    @Mock
    private RegionServicio regiones;

    @InjectMocks
    private BoletaServicio servicio;

    private Producto monstera;
    private Producto calathea;

    @BeforeEach
    void preparar() {
        monstera = producto("PL-001", "Monstera deliciosa", 24990, null, 18);
        calathea = producto("PL-005", "Calathea orbifolia", 18990, 15990, 4);
    }

    private static Producto producto(String codigo, String nombre, int precio, Integer oferta, int stock) {
        Producto p = new Producto(codigo);
        p.setNombre(nombre);
        p.setPrecio(BigDecimal.valueOf(precio));
        p.setPrecioOferta(oferta == null ? null : BigDecimal.valueOf(oferta));
        p.setStock(stock);
        return p;
    }

    private static Comuna providencia() {
        return new Comuna("13123", "Providencia", 1, new Region("13", "Metropolitana", 7));
    }

    private static BoletaSolicitud solicitud(String cupon, BoletaSolicitud.Linea... lineas) {
        return new BoletaSolicitud("Ana", "Paz", "ana.paz@gmail.com", "13", "13123",
                "Los Crisantemos 123", null, cupon, List.of(lineas));
    }

    /** Simula el guardado: MySQL asignaria el id 13. */
    private void simularGuardado() {
        when(boletas.saveAndFlush(any(Boleta.class))).thenAnswer(invocacion -> {
            Boleta boleta = invocacion.getArgument(0);
            ReflectionTestUtils.setField(boleta, "id", 13L);
            return boleta;
        });
    }

    @Test
    @DisplayName("congela el precio de oferta, descuenta stock y aplica el cupon")
    void creaBoleta() {
        when(regiones.comunaValida("13123", "13")).thenReturn(providencia());
        when(productos.buscarParaVenta("PL-001")).thenReturn(Optional.of(monstera));
        when(productos.buscarParaVenta("PL-005")).thenReturn(Optional.of(calathea));
        simularGuardado();

        BoletaDto boleta = servicio.crear(solicitud("botanik10",
                new BoletaSolicitud.Linea("PL-001", 2), new BoletaSolicitud.Linea("PL-005", 1)), null);

        assertEquals("ORD-1013", boleta.numero());
        assertEquals(0, new BigDecimal("15990").compareTo(boleta.lineas().get(1).precio()), "se cobra la oferta");
        assertEquals(0, new BigDecimal("65970").compareTo(boleta.subtotal()));
        assertEquals(0, new BigDecimal("6597").compareTo(boleta.descuento()));
        assertEquals(0, new BigDecimal("59373").compareTo(boleta.total()));
        assertEquals(16, monstera.getStock());
        assertEquals(3, calathea.getStock());
    }

    @Test
    @DisplayName("si no alcanza el stock lanza conflicto y no guarda la boleta")
    void stockInsuficiente() {
        when(regiones.comunaValida("13123", "13")).thenReturn(providencia());
        when(productos.buscarParaVenta("PL-005")).thenReturn(Optional.of(calathea));

        ConflictoException error = assertThrows(ConflictoException.class,
                () -> servicio.crear(solicitud(null, new BoletaSolicitud.Linea("PL-005", 5)), null));

        assertEquals("No queda stock suficiente de Calathea orbifolia. Disponible: 4.", error.getMessage());
        verify(boletas, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("un cupon inexistente se rechaza")
    void cuponInexistente() {
        when(regiones.comunaValida("13123", "13")).thenReturn(providencia());
        when(productos.buscarParaVenta("PL-001")).thenReturn(Optional.of(monstera));

        assertThrows(ReglaNegocioException.class,
                () -> servicio.crear(solicitud("GRATIS100", new BoletaSolicitud.Linea("PL-001", 1)), null));
    }

    @Test
    @DisplayName("cancelar repone el stock y una boleta cancelada no se reabre")
    void cancelar() {
        Boleta boleta = new Boleta();
        boleta.setNumero("ORD-1013");
        boleta.setEstado(EstadoBoleta.PENDIENTE);
        boleta.setComuna(providencia());
        boleta.setSubtotal(BigDecimal.ZERO);
        boleta.setDescuento(BigDecimal.ZERO);
        boleta.setTotal(BigDecimal.ZERO);
        boleta.agregarDetalle(new DetalleBoleta(monstera, "PL-001", "Monstera deliciosa", BigDecimal.valueOf(24990), 2));
        when(boletas.findByNumero("ORD-1013")).thenReturn(Optional.of(boleta));

        servicio.cambiarEstado("ORD-1013", "cancelada");

        assertEquals(20, monstera.getStock());
        assertThrows(ConflictoException.class, () -> servicio.cambiarEstado("ORD-1013", "pendiente"));
    }
}
