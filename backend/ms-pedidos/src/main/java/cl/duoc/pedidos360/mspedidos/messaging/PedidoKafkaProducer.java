package cl.duoc.pedidos360.mspedidos.messaging;

import cl.duoc.pedidos360.events.PedidoVentaEvent;
import cl.duoc.pedidos360.mspedidos.entity.Pedido;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Productor Kafka: publica en el topico "pedidos.ventas" cada pedido creado, con sus items.
 * Convive con PedidoEventPublisher (RabbitMQ): no lo reemplaza ni lo modifica.
 *
 * El envio es asincrono: KafkaTemplate.send devuelve un CompletableFuture y el resultado se maneja con
 * callbacks (onSuccess / onFailure), asi sabemos de inmediato si el broker confirmo el guardado
 * (acks=all) o si el envio fallo. Igual que con RabbitMQ, un fallo de Kafka NO debe romper la
 * creacion del pedido: el error se registra en el log y el futuro se completa de forma excepcional.
 */
@Component
public class PedidoKafkaProducer {

    private static final Logger log = LoggerFactory.getLogger(PedidoKafkaProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public PedidoKafkaProducer(KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topics.pedidos-ventas}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    /**
     * Publica el evento de venta. Nunca lanza excepcion: devuelve el futuro del envio para quien quiera
     * esperar la confirmacion (los callbacks de log ya estan registrados).
     */
    public CompletableFuture<SendResult<String, Object>> publicarVenta(Pedido p) {
        try {
            PedidoVentaEvent ev = construirEvento(p);
            // La clave (id del pedido) asegura que los eventos de un mismo pedido vayan a la misma particion.
            CompletableFuture<SendResult<String, Object>> futuro =
                    kafkaTemplate.send(topic, String.valueOf(p.getId()), ev);
            return futuro.whenComplete((res, ex) -> {
                if (ex != null) {
                    onFailure(p.getId(), ex);
                } else {
                    onSuccess(p.getId(), res);
                }
            });
        } catch (Exception e) {
            onFailure(p.getId(), e);
            return CompletableFuture.failedFuture(e);
        }
    }

    private PedidoVentaEvent construirEvento(Pedido p) {
        List<PedidoVentaEvent.ItemVenta> items = p.getItems() == null ? List.of()
                : p.getItems().stream()
                        .map(i -> new PedidoVentaEvent.ItemVenta(i.getNombreProducto(), i.getCantidad(), i.getPrecioUnitario()))
                        .toList();
        return new PedidoVentaEvent(p.getId(), p.getClienteEmail(), p.getTotal(),
                p.getEstado(), items, LocalDateTime.now().toString());
    }

    /** El broker confirmo el guardado del evento. */
    private void onSuccess(Long pedidoId, SendResult<String, Object> res) {
        if (res == null || res.getRecordMetadata() == null) {
            log.info("Evento Kafka confirmado topic={} pedidoId={}", topic, pedidoId);
            return;
        }
        RecordMetadata md = res.getRecordMetadata();
        log.info("Evento Kafka publicado topic={} particion={} offset={} pedidoId={}",
                topic, md.partition(), md.offset(), pedidoId);
    }

    /** El envio fallo (broker caido, timeout, serializacion...). Se registra y NO se propaga. */
    private void onFailure(Long pedidoId, Throwable ex) {
        log.error("No se pudo publicar en Kafka topic={} pedidoId={}: {}", topic, pedidoId, ex.getMessage());
    }
}
