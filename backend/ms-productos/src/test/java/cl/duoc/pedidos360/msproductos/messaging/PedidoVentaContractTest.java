package cl.duoc.pedidos360.msproductos.messaging;

import cl.duoc.pedidos360.events.PedidoVentaEvent;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Contrato del topico pedidos.ventas (lado consumidor): el JSON que publica ms-pedidos (ver README)
 * se deserializa al record PedidoVentaEvent que usa el consumidor.
 */
class PedidoVentaContractTest {

    private static final String JSON_DEL_CONTRATO = """
            {"pedidoId":12,"clienteEmail":"cliente@duocuc.cl","total":25980.0,"estado":"PENDIENTE",
             "items":[{"nombreProducto":"Teclado","cantidad":2,"precioUnitario":12990.0}],
             "ocurridoEn":"2026-11-03T21:15:00.123"}""";

    @Test
    void el_json_del_productor_se_deserializa_al_dto_del_consumidor() {
        try (JacksonJsonDeserializer<PedidoVentaEvent> deserializer =
                new JacksonJsonDeserializer<>(PedidoVentaEvent.class)) {
            PedidoVentaEvent ev = deserializer.deserialize("pedidos.ventas", JSON_DEL_CONTRATO.getBytes(StandardCharsets.UTF_8));

            assertEquals(12L, ev.pedidoId());
            assertEquals("cliente@duocuc.cl", ev.clienteEmail());
            assertEquals(25980.0, ev.total());
            assertEquals(1, ev.items().size());
            assertEquals("Teclado", ev.items().get(0).nombreProducto());
            assertEquals(2, ev.items().get(0).cantidad());
        }
    }

    @Test
    void un_payload_que_no_es_json_no_se_puede_deserializar() {
        try (JacksonJsonDeserializer<PedidoVentaEvent> deserializer =
                new JacksonJsonDeserializer<>(PedidoVentaEvent.class)) {
            // En produccion ErrorHandlingDeserializer captura esta excepcion y el mensaje termina en el DLT.
            assertThrows(RuntimeException.class,
                    () -> deserializer.deserialize("pedidos.ventas", "no-es-json".getBytes(StandardCharsets.UTF_8)));
        }
    }
}
