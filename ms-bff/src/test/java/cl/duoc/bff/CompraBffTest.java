package cl.duoc.bff;

import cl.duoc.bff.client.EventosClient;
import cl.duoc.bff.config.RabbitMQConfig;
import cl.duoc.bff.dto.EventoDto;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.client.HttpClientErrorException;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "azure.issuer=https://test", "azure.jwk-set-uri=https://test/keys", "azure.client-id=test"})
class CompraBffTest {

    @Autowired MockMvc mvc;
    @MockBean EventosClient eventosClient;
    @MockBean RabbitTemplate rabbitTemplate;

    private static final RequestPostProcessor CLIENTE = jwt()
            .jwt(j -> j.claim("preferred_username", "cliente1"))
            .authorities(new SimpleGrantedAuthority("cliente"));

    @Test
    void sinTokenRetorna401() throws Exception {
        mvc.perform(post("/api/compras")).andExpect(status().isUnauthorized());
    }

    @Test
    void compraDevuelveResumenYProduceEnCola1() throws Exception {
        when(eventosClient.buscarEvento(eq(1L), anyString())).thenReturn(
                new EventoDto(1L, "Concierto Rock Calama", LocalDate.of(2030, 3, 15), new BigDecimal("25000")));
        mvc.perform(post("/api/compras").with(CLIENTE).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventoId\":1,\"cantidad\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.evento", is("Concierto Rock Calama")))
                .andExpect(jsonPath("$.precioUnitario", is(25000)))
                .andExpect(jsonPath("$.total", is(75000)))
                .andExpect(jsonPath("$.usuario", is("cliente1")));
        verify(rabbitTemplate).convertAndSend(eq(RabbitMQConfig.EXCHANGE), eq(RabbitMQConfig.RK_COLA_1), any(Object.class));
    }

    @Test
    void eventoInexistenteRetorna404YVaACola2() throws Exception {
        when(eventosClient.buscarEvento(eq(99L), anyString()))
                .thenThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", null, null, null));
        mvc.perform(post("/api/compras").with(CLIENTE).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventoId\":99,\"cantidad\":1}"))
                .andExpect(status().isNotFound());
        verify(rabbitTemplate).convertAndSend(eq(RabbitMQConfig.DLX), eq(RabbitMQConfig.RK_COLA_2), any(Object.class));
    }

    @Test
    void cantidadInvalidaRetorna400() throws Exception {
        mvc.perform(post("/api/compras").with(CLIENTE).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventoId\":1,\"cantidad\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void clienteNoPuedeConsumirCola() throws Exception {
        mvc.perform(post("/api/cola/consumir").with(CLIENTE)).andExpect(status().isForbidden());
        mvc.perform(get("/api/cola/estado").with(CLIENTE)).andExpect(status().isForbidden());
    }
}
