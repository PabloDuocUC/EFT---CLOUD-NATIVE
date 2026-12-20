package cl.duoc.bff.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

// Resumen que recibe el cliente al comprar
public record ResumenCompra(
        Long eventoId,
        String evento,
        LocalDate fecha,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal total,
        String usuario,
        String estado) {
}
