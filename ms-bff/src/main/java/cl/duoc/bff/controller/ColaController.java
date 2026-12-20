package cl.duoc.bff.controller;

import cl.duoc.bff.config.RabbitMQConfig;
import cl.duoc.bff.messaging.CompraConsumer;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.QueueInformation;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/cola")
public class ColaController {

    private final CompraConsumer consumer;
    private final AmqpAdmin amqpAdmin;

    public ColaController(CompraConsumer consumer, AmqpAdmin amqpAdmin) {
        this.consumer = consumer;
        this.amqpAdmin = amqpAdmin;
    }

    // Consume: procesa la cola 1 y registra las compras en Oracle
    @PostMapping("/consumir")
    public Map<String, Integer> consumir(@AuthenticationPrincipal Jwt jwt) {
        return consumer.consumirCola1(jwt.getTokenValue());
    }

    // Mensajes pendientes en cada cola
    @GetMapping("/estado")
    public Map<String, Integer> estado() {
        return Map.of(
                RabbitMQConfig.COLA_1, mensajes(RabbitMQConfig.COLA_1),
                RabbitMQConfig.COLA_2, mensajes(RabbitMQConfig.COLA_2));
    }

    private int mensajes(String cola) {
        QueueInformation info = amqpAdmin.getQueueInfo(cola);
        return info == null ? 0 : info.getMessageCount();
    }
}
