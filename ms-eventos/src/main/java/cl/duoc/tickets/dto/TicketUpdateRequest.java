package cl.duoc.tickets.dto;

import cl.duoc.tickets.model.EstadoTicket;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

// Campos opcionales: solo se modifica lo enviado
public record TicketUpdateRequest(
        String eventoNombre,
        @DecimalMin("0") BigDecimal precio,
        EstadoTicket estado,
        String asiento) {
}
