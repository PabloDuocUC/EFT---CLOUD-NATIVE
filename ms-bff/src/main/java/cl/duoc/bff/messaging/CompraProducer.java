package cl.duoc.bff.messaging;

import cl.duoc.bff.config.RabbitMQConfig;
import cl.duoc.bff.dto.CompraMensaje;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

// Publica las compras en la cola 1 y las que fallan en la cola 2
@Component
public class CompraProducer {

    private static final Logger log = LoggerFactory.getLogger(CompraProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public CompraProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void enviarCola1(CompraMensaje mensaje) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, RabbitMQConfig.RK_COLA_1, mensaje);
            log.info("Cola 1 <- compra evento {} x{}", mensaje.eventoId(), mensaje.cantidad());
        } catch (AmqpException e) {
            enviarCola2(mensaje.conError("Fallo envio a cola 1: " + e.getMessage()));
        }
    }

    public void enviarCola2(CompraMensaje mensaje) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.DLX, RabbitMQConfig.RK_COLA_2, mensaje);
            log.warn("Cola 2 <- compra evento {}: {}", mensaje.eventoId(), mensaje.error());
        } catch (AmqpException e) {
            log.error("No se pudo enviar a cola 2: {}", e.getMessage());
        }
    }
}
