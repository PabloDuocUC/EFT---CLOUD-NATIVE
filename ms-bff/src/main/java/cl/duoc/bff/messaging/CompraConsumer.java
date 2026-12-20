package cl.duoc.bff.messaging;

import cl.duoc.bff.client.EventosClient;
import cl.duoc.bff.config.RabbitMQConfig;
import cl.duoc.bff.dto.CompraMensaje;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.GetResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

// Consume la cola 1 y registra cada compra en ms-eventos (Oracle + S3)
@Component
public class CompraConsumer {

    private static final Logger log = LoggerFactory.getLogger(CompraConsumer.class);
    private static final int MAX_MENSAJES = 100;

    private final RabbitTemplate rabbitTemplate;
    private final EventosClient eventosClient;
    private final ObjectMapper objectMapper;

    public CompraConsumer(RabbitTemplate rabbitTemplate, EventosClient eventosClient, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.eventosClient = eventosClient;
        this.objectMapper = objectMapper;
    }

    public Map<String, Integer> consumirCola1(String token) {
        int registradas = 0;
        int rechazadas = 0;
        for (int i = 0; i < MAX_MENSAJES; i++) {
            Boolean ok = rabbitTemplate.execute(channel -> {
                GetResponse respuesta = channel.basicGet(RabbitMQConfig.COLA_1, false);
                if (respuesta == null) {
                    return null;
                }
                long tag = respuesta.getEnvelope().getDeliveryTag();
                try {
                    CompraMensaje m = objectMapper.readValue(respuesta.getBody(), CompraMensaje.class);
                    eventosClient.registrarCompra(m, token);
                    channel.basicAck(tag, false);
                    return true;
                } catch (Exception e) {
                    // Sin requeue: el DLX lo envia a la cola 2
                    log.warn("Compra rechazada: {}", e.getMessage());
                    channel.basicReject(tag, false);
                    return false;
                }
            });
            if (ok == null) {
                break;
            }
            if (ok) registradas++; else rechazadas++;
        }
        return Map.of("registradasEnOracle", registradas, "enviadasACola2", rechazadas);
    }
}
