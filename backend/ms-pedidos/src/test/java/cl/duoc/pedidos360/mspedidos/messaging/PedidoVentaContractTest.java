package cl.duoc.pedidos360.mspedidos.messaging;

import cl.duoc.pedidos360.events.PedidoVentaEvent;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Contrato del topico pedidos.ventas (lado productor): el JSON que sale de ms-pedidos tiene exactamente
 * los campos que espera el consumidor de ms-productos (mismo record PedidoVentaEvent en ambos servicios).
 */
class PedidoVentaContractTest {

    private final PedidoVentaEvent evento = new PedidoVentaEvent(7L, "cliente@duocuc.cl", 25980.0, "PENDIENTE",
            List.of(new PedidoVentaEvent.ItemVenta("Teclado", 2, 12990.0)), "2026-11-03T21:15:00");

    @Test
    void el_json_publicado_contiene_los_campos_del_contrato() {
        try (JacksonJsonSerializer<PedidoVentaEvent> serializer = new JacksonJsonSerializer<>()) {
            String json = new String(serializer.serialize("pedidos.ventas", evento), StandardCharsets.UTF_8);

            for (String campo : List.of("\"pedidoId\":7", "\"clienteEmail\":\"cliente@duocuc.cl\"", "\"total\":25980.0",
                    "\"estado\":\"PENDIENTE\"", "\"items\":[", "\"nombreProducto\":\"Teclado\"", "\"cantidad\":2",
                    "\"precioUnitario\":12990.0", "\"ocurridoEn\"")) {
                assertTrue(json.contains(campo), "falta " + campo + " en " + json);
            }
        }
    }

    @Test
    void ida_y_vuelta_serializador_deserializador_conserva_el_evento() {
        try (JacksonJsonSerializer<PedidoVentaEvent> serializer = new JacksonJsonSerializer<>();
                JacksonJsonDeserializer<PedidoVentaEvent> deserializer =
                        new JacksonJsonDeserializer<>(PedidoVentaEvent.class)) {
            byte[] bytes = serializer.serialize("pedidos.ventas", evento);

            assertEquals(evento, deserializer.deserialize("pedidos.ventas", bytes));
        }
    }
}
