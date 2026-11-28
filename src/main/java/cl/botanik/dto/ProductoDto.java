package cl.botanik.dto;

import cl.botanik.modelo.Etiqueta;
import cl.botanik.modelo.Producto;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.util.List;

/**
 * Producto tal como lo recibe el frontend. Tiene la misma forma que los
 * objetos de src/data/productos.js, asi los componentes de React no cambiaron.
 *
 * Los campos nulos no se envian: un producto sin oferta no trae
 * "precioOferta", igual que en el arreglo original.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProductoDto(
        String codigo,
        String nombre,
        String descripcion,
        BigDecimal precio,
        BigDecimal precioOferta,
        Integer stock,
        Integer stockCritico,
        String categoria,
        String subcategoria,
        List<String> etiquetas,
        boolean destacado,
        String imagen,
        List<String> imagenes) {

    public static ProductoDto desde(Producto p) {
        return new ProductoDto(
                p.getCodigo(),
                p.getNombre(),
                p.getDescripcion(),
                p.getPrecio(),
                p.getPrecioOferta(),
                p.getStock(),
                p.getStockCritico(),
                p.getCategoria().getId(),
                p.getSubcategoria().getClave(),
                p.getEtiquetas().stream().map(Etiqueta::getId).toList(),
                p.isDestacado(),
                p.getImagen(),
                List.copyOf(p.getImagenes()));
    }
}
