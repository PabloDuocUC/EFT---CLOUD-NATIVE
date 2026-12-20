package cl.duoc.bff.service;

import cl.duoc.bff.client.EventosClient;
import cl.duoc.bff.dto.CompraMensaje;
import cl.duoc.bff.dto.CompraRequest;
import cl.duoc.bff.dto.EventoDto;
import cl.duoc.bff.dto.ResumenCompra;
import cl.duoc.bff.messaging.CompraProducer;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

import java.math.BigDecimal;

@Service
public class CompraService {

    private final EventosClient eventosClient;
    private final CompraProducer producer;

    public CompraService(EventosClient eventosClient, CompraProducer producer) {
        this.eventosClient = eventosClient;
        this.producer = producer;
    }

    // Arma el resumen y lo envia a la cola 1; si el evento no existe va a la cola 2
    public ResumenCompra comprar(CompraRequest req, String usuario, String token) {
        EventoDto evento;
        try {
            evento = eventosClient.buscarEvento(req.eventoId(), token);
        } catch (HttpClientErrorException.NotFound e) {
            String error = "Evento " + req.eventoId() + " no existe";
            producer.enviarCola2(CompraMensaje.deError(req, usuario, error));
            throw new NoEncontradoException(error);
        }
        BigDecimal total = evento.precio().multiply(BigDecimal.valueOf(req.cantidad()));
        ResumenCompra resumen = new ResumenCompra(evento.id(), evento.nombre(), evento.fecha(),
                req.cantidad(), evento.precio(), total, usuario, "EN_COLA");
        producer.enviarCola1(CompraMensaje.de(resumen));
        return resumen;
    }
}
