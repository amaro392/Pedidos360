package cl.duoc.pedidos360.msproductos.messaging;

import cl.duoc.pedidos360.events.PedidoVentaEvent;
import cl.duoc.pedidos360.msproductos.analitica.VentasAnaliticaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumidor Kafka del topico "pedidos.ventas".
 *
 * Es solo la capa de entrada de infraestructura: delega en VentasAnaliticaService, donde viven la
 * validacion y el calculo. Si el servicio lanza una excepcion, el DefaultErrorHandler
 * (KafkaErrorHandlerConfig) aplica reintentos con backoff y, al final, reenvia el evento a pedidos.ventas.DLT.
 */
@Component
public class PedidoVentaConsumer {

    private static final Logger log = LoggerFactory.getLogger(PedidoVentaConsumer.class);
    private final VentasAnaliticaService analitica;

    public PedidoVentaConsumer(VentasAnaliticaService analitica) {
        this.analitica = analitica;
    }

    // concurrency = 3: tres hilos del mismo consumer group, uno por particion del topico (3 particiones),
    // leen en paralelo.
    @KafkaListener(topics = "${app.kafka.topics.pedidos-ventas}",
            groupId = "${spring.kafka.consumer.group-id}",
            concurrency = "${app.kafka.consumer.concurrency:3}")
    public void onPedidoVenta(PedidoVentaEvent ev) {
        analitica.registrar(ev);
        log.info("Venta procesada pedidoId={}", ev.pedidoId());
    }
}
