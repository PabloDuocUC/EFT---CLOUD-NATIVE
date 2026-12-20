package cl.duoc.bff.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CompraRequest(
        @NotNull Long eventoId,
        @NotNull @Min(1) @Max(10) Integer cantidad) {
}
