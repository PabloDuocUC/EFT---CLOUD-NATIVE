package cl.duoc.bff.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EventoDto(Long id, String nombre, LocalDate fecha, BigDecimal precio) {
}
