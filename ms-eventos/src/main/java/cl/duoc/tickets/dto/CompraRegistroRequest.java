package cl.duoc.tickets.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

// Compra enviada por el BFF al consumir la cola 1
public record CompraRegistroRequest(
        @NotNull Long eventoId,
        @NotNull @Min(1) Integer cantidad,
        @NotNull BigDecimal precioUnitario,
        @NotNull BigDecimal total,
        @NotBlank String usuario) {
}
