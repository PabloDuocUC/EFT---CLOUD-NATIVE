package cl.duoc.tickets.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EventoRequest(
        @NotBlank String nombre,
        @NotNull @FutureOrPresent LocalDate fecha,
        @NotNull @DecimalMin("1") BigDecimal precio) {
}
