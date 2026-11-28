package cl.botanik.servicio;

import cl.botanik.dto.BoletaDto;
import cl.botanik.dto.BoletaSolicitud;
import cl.botanik.dto.EstadoDto;
import cl.botanik.excepcion.ConflictoException;
import cl.botanik.excepcion.RecursoNoEncontradoException;
import cl.botanik.excepcion.ReglaNegocioException;
import cl.botanik.modelo.Boleta;
import cl.botanik.modelo.Cupon;
import cl.botanik.modelo.DetalleBoleta;
import cl.botanik.modelo.EstadoBoleta;
import cl.botanik.modelo.Producto;
import cl.botanik.repositorio.BoletaRepositorio;
import cl.botanik.repositorio.ProductoRepositorio;
import cl.botanik.repositorio.UsuarioRepositorio;
import cl.botanik.seguridad.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Logica de negocio de las ventas.
 *
 * Crear una boleta es una sola transaccion: o se registran la boleta, su
 * detalle y el descuento de stock, o no se registra nada. Si a mitad de camino
 * un producto no tiene stock, se deshace todo lo anterior.
 */
@Service
@Transactional
public class BoletaServicio {

    private final BoletaRepositorio boletas;
    private final ProductoRepositorio productos;
    private final UsuarioRepositorio usuarios;
    private final RegionServicio regiones;

    public BoletaServicio(BoletaRepositorio boletas, ProductoRepositorio productos,
                          UsuarioRepositorio usuarios, RegionServicio regiones) {
        this.boletas = boletas;
        this.productos = productos;
        this.usuarios = usuarios;
        this.regiones = regiones;
    }

    @Transactional(readOnly = true)
    public List<BoletaDto> listar() {
        return boletas.findAllByOrderByIdDesc().stream().map(BoletaDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public BoletaDto obtener(String numero) {
        return BoletaDto.desde(buscar(numero));
    }

    public List<EstadoDto> estados() {
        return Arrays.stream(EstadoBoleta.values()).map(EstadoDto::desde).toList();
    }

    /**
     * Registra una compra.
     *
     * @param comprador quien compra, o null si es un invitado sin cuenta
     */
    public BoletaDto crear(BoletaSolicitud s, UsuarioAutenticado comprador) {
        Boleta boleta = new Boleta();
        boleta.setFecha(LocalDate.now());
        boleta.setEstado(EstadoBoleta.PENDIENTE);
        boleta.setClienteNombre(s.nombre().trim() + " " + s.apellidos().trim());
        boleta.setClienteCorreo(s.correo().trim().toLowerCase());
        boleta.setComuna(regiones.comunaValida(s.comuna(), s.region()));
        boleta.setDireccion(s.direccion().trim());
        boleta.setIndicaciones(s.indicaciones() == null || s.indicaciones().isBlank() ? null : s.indicaciones().trim());

        if (comprador != null) {
            boleta.setUsuario(usuarios.findById(comprador.run()).orElse(null));
        }

        // Si el carrito trae el mismo producto en dos lineas, se suman.
        Map<String, Integer> cantidades = new LinkedHashMap<>();
        s.lineas().forEach(linea -> cantidades.merge(linea.codigo().trim().toUpperCase(), linea.cantidad(), Integer::sum));

        BigDecimal subtotal = BigDecimal.ZERO;

        for (Map.Entry<String, Integer> linea : cantidades.entrySet()) {
            // Lectura con bloqueo: nadie mas descuenta este stock hasta terminar.
            Producto producto = productos.buscarParaVenta(linea.getKey())
                    .orElseThrow(() -> new ReglaNegocioException("lineas", "El producto " + linea.getKey() + " ya no existe."));

            int cantidad = linea.getValue();

            if (producto.getStock() < cantidad) {
                throw new ConflictoException("No queda stock suficiente de " + producto.getNombre()
                        + ". Disponible: " + producto.getStock() + ".");
            }

            // Se congela el precio vigente de este momento.
            BigDecimal precio = producto.precioVigente();
            boleta.agregarDetalle(new DetalleBoleta(producto, producto.getCodigo(), producto.getNombre(), precio, cantidad));
            subtotal = subtotal.add(precio.multiply(BigDecimal.valueOf(cantidad)));
            producto.descontarStock(cantidad);
        }

        BigDecimal descuento = BigDecimal.ZERO;

        if (s.cupon() != null && !s.cupon().isBlank()) {
            Cupon cupon = Cupon.buscar(s.cupon())
                    .orElseThrow(() -> new ReglaNegocioException("cupon", "El cupon " + s.cupon() + " no existe."));
            descuento = cupon.calcularDescuento(subtotal);
            boleta.setCupon(cupon.name());
        }

        boleta.setSubtotal(subtotal);
        boleta.setDescuento(descuento);
        boleta.setTotal(subtotal.subtract(descuento));

        // Primero se guarda para obtener el id; con el id se arma el numero visible.
        boletas.saveAndFlush(boleta);
        boleta.asignarNumeroDesdeId();
        return BoletaDto.desde(boleta);
    }

    /**
     * Cambia el estado de una boleta. Al cancelarla, el stock vendido vuelve al
     * inventario. Una boleta cancelada es definitiva: no se puede reabrir.
     */
    public BoletaDto cambiarEstado(String numero, String estado) {
        Boleta boleta = buscar(numero);
        EstadoBoleta nuevo = EstadoBoleta.desdeClave(estado);

        if (boleta.getEstado() == EstadoBoleta.CANCELADA && nuevo != EstadoBoleta.CANCELADA) {
            throw new ConflictoException("Una boleta cancelada no se puede reabrir.");
        }

        if (nuevo == EstadoBoleta.CANCELADA && boleta.getEstado() != EstadoBoleta.CANCELADA) {
            for (DetalleBoleta detalle : boleta.getDetalles()) {
                if (detalle.getProducto() != null) {
                    detalle.getProducto().reponerStock(detalle.getCantidad());
                }
            }
        }

        boleta.setEstado(nuevo);
        return BoletaDto.desde(boleta);
    }

    private Boleta buscar(String numero) {
        return boletas.findByNumero(numero.trim().toUpperCase())
                .orElseThrow(() -> new RecursoNoEncontradoException("La boleta " + numero + " no existe."));
    }
}
