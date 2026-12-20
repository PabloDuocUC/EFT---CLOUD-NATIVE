package cl.duoc.tickets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import software.amazon.awssdk.services.s3.S3Client;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb",
        "azure.issuer=https://test", "azure.jwk-set-uri=https://test/keys", "azure.client-id=test"})
class SeguridadEndpointsTest {

    @Autowired MockMvc mvc;
    @MockBean S3Client s3Client;

    private static final RequestPostProcessor ADMIN = jwt().authorities(new SimpleGrantedAuthority("admin"));
    private static final RequestPostProcessor CLIENTE = jwt().authorities(new SimpleGrantedAuthority("cliente"));

    private static final String EVENTO = """
            {"nombre":"Concierto Rock Calama","fecha":"2030-03-15","precio":25000}
            """;

    @Test
    void sinTokenRetorna401() throws Exception {
        mvc.perform(get("/api/eventos")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminCreaEventoYClienteLoVe() throws Exception {
        mvc.perform(post("/api/eventos").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(EVENTO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre", is("Concierto Rock Calama")));
        mvc.perform(get("/api/eventos").with(CLIENTE)).andExpect(status().isOk());
    }

    @Test
    void clienteNoPuedeCrearEvento() throws Exception {
        mvc.perform(post("/api/eventos").with(CLIENTE).contentType(MediaType.APPLICATION_JSON).content(EVENTO))
                .andExpect(status().isForbidden());
    }

    @Test
    void registraCompraConTotalCorrecto() throws Exception {
        String id = mvc.perform(post("/api/eventos").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(EVENTO))
                .andReturn().getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1");
        String compra = """
                {"eventoId":%s,"cantidad":3,"precioUnitario":25000,"total":75000,"usuario":"cliente1"}
                """.formatted(id);
        mvc.perform(post("/api/compras/registro").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(compra))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total", is(75000.0)))
                .andExpect(jsonPath("$.s3Key", is("compras/evento-" + id + "/compra-1.txt")));
    }

    @Test
    void compraConTotalIncorrectoRetorna409() throws Exception {
        String id = mvc.perform(post("/api/eventos").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(EVENTO))
                .andReturn().getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1");
        String compra = """
                {"eventoId":%s,"cantidad":2,"precioUnitario":25000,"total":1000,"usuario":"cliente1"}
                """.formatted(id);
        mvc.perform(post("/api/compras/registro").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(compra))
                .andExpect(status().isConflict());
    }

    @Test
    void eventoInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/eventos/9999").with(CLIENTE)).andExpect(status().isNotFound());
    }

    @Test
    void clientePuedeDescargarTickets() throws Exception {
        mvc.perform(get("/api/tickets/usuario/sin-tickets/descarga").with(CLIENTE))
                .andExpect(status().isNotFound());
    }

    @Test
    void clienteNoPuedeEliminarTickets() throws Exception {
        mvc.perform(delete("/api/tickets/1").with(CLIENTE)).andExpect(status().isForbidden());
    }
}
