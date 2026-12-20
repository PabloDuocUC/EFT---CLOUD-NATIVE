package cl.duoc.bff.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Mensaje que viaja por las colas
public record CompraMensaje(
        Long eventoId,
        String evento,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal total,
        String usuario,
        LocalDateTime fechaSolicitud,
        String error) {

    public static CompraMensaje de(ResumenCompra r) {
        return new CompraMensaje(r.eventoId(), r.evento(), r.cantidad(), r.precioUnitario(),
                r.total(), r.usuario(), LocalDateTime.now(), null);
    }

    public static CompraMensaje deError(CompraRequest req, String usuario, String error) {
        return new CompraMensaje(req.eventoId(), null, req.cantidad(), null, null,
                usuario, LocalDateTime.now(), error);
    }

    public CompraMensaje conError(String error) {
        return new CompraMensaje(eventoId, evento, cantidad, precioUnitario, total, usuario, fechaSolicitud, error);
    }
}
