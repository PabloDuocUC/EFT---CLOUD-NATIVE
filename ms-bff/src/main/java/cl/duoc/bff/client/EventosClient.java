package cl.duoc.bff.client;

import cl.duoc.bff.dto.CompraMensaje;
import cl.duoc.bff.dto.EventoDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

// Llamadas REST al microservicio de eventos
@Component
public class EventosClient {

    private final RestClient restClient;

    public EventosClient(@Value("${ms.eventos.url}") String url) {
        this.restClient = RestClient.builder().baseUrl(url).build();
    }

    public EventoDto buscarEvento(Long id, String token) {
        return restClient.get()
                .uri("/api/eventos/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(EventoDto.class);
    }

    public void registrarCompra(CompraMensaje m, String token) {
        restClient.post()
                .uri("/api/compras/registro")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("eventoId", m.eventoId(), "cantidad", m.cantidad(),
                        "precioUnitario", m.precioUnitario(), "total", m.total(), "usuario", m.usuario()))
                .retrieve()
                .toBodilessEntity();
    }
}
