package cl.duoc.pedidos360.ms_notificaciones.messaging.cliente;

import cl.duoc.pedidos360.events.ClienteEvent;
import cl.duoc.pedidos360.ms_notificaciones.service.NotificacionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumidor Kafka del topico "clientes.registro".
 *
 * Es solo la capa de entrada de infraestructura: recibe el evento ya deserializado y lo delega en
 * NotificacionService. La validacion y la logica de dominio (armar la notificacion) viven en el servicio.
 * Si el servicio lanza una excepcion, el DefaultErrorHandler (KafkaErrorHandlerConfig) aplica los
 * reintentos con backoff y, al final, reenvia el evento al topico clientes.registro.DLT.
 *
 * Es independiente de los consumidores RabbitMQ (pedidos, tickets, documentos).
 */
@Component
public class ClienteEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ClienteEventConsumer.class);
    private final NotificacionService service;

    public ClienteEventConsumer(NotificacionService service) {
        this.service = service;
    }

    // concurrency = 3: tres hilos del mismo consumer group, uno por particion del topico (3 particiones),
    // leen en paralelo.
    @KafkaListener(topics = "${app.kafka.topics.clientes-registro}",
            groupId = "${spring.kafka.consumer.group-id}",
            concurrency = "${app.kafka.consumer.concurrency:3}")
    public void onClienteRegistrado(ClienteEvent ev) {
        service.registrarBienvenida(ev);
        log.info("Evento clientes.registro procesado clienteId={}", ev.clienteId());
    }
}
