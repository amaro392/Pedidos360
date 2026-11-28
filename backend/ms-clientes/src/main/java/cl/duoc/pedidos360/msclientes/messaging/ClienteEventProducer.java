package cl.duoc.pedidos360.msclientes.messaging;

import cl.duoc.pedidos360.events.ClienteEvent;
import cl.duoc.pedidos360.msclientes.entity.Cliente;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

/**
 * Productor Kafka: publica en "clientes.registro" cada cliente nuevo.
 *
 * El envio es asincrono: se reacciona con callbacks al CompletableFuture que devuelve KafkaTemplate.send
 * (confirmacion del broker o fallo). Un fallo de Kafka no interrumpe el registro del cliente.
 */
@Component
public class ClienteEventProducer {

    private static final Logger log = LoggerFactory.getLogger(ClienteEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public ClienteEventProducer(KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topics.clientes-registro}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    /** Publica el evento. Nunca lanza excepcion: devuelve el futuro del envio. */
    public CompletableFuture<SendResult<String, Object>> publicarRegistrado(Cliente c) {
        try {
            ClienteEvent ev = new ClienteEvent(c.getId(), c.getNombre(), c.getEmail(),
                    "CLIENTE_REGISTRADO", LocalDateTime.now().toString());
            // La clave (id del cliente) mantiene los eventos de un mismo cliente en la misma particion.
            CompletableFuture<SendResult<String, Object>> futuro =
                    kafkaTemplate.send(topic, String.valueOf(c.getId()), ev);
            return futuro.whenComplete((res, ex) -> {
                if (ex != null) {
                    onFailure(c.getId(), ex);
                } else {
                    onSuccess(c.getId(), res);
                }
            });
        } catch (Exception e) {
            onFailure(c.getId(), e);
            return CompletableFuture.failedFuture(e);
        }
    }

    /** El broker confirmo el guardado del evento. */
    private void onSuccess(Long clienteId, SendResult<String, Object> res) {
        if (res == null || res.getRecordMetadata() == null) {
            log.info("Evento Kafka confirmado topic={} clienteId={}", topic, clienteId);
            return;
        }
        RecordMetadata md = res.getRecordMetadata();
        log.info("Evento Kafka publicado topic={} particion={} offset={} clienteId={}",
                topic, md.partition(), md.offset(), clienteId);
    }

    /** El envio fallo. Se registra y NO se propaga. */
    private void onFailure(Long clienteId, Throwable ex) {
        log.error("No se pudo publicar en Kafka topic={} clienteId={}: {}", topic, clienteId, ex.getMessage());
    }
}
