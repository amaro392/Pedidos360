package cl.duoc.pedidos360.msclientes.messaging;

import cl.duoc.pedidos360.events.ClienteEvent;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Contrato del topico clientes.registro (lado productor): el JSON que sale de ms-clientes tiene exactamente
 * los campos que espera el consumidor de ms-notificaciones (mismo record ClienteEvent en ambos servicios).
 */
class ClienteEventContractTest {

    private final ClienteEvent evento =
            new ClienteEvent(3L, "Ana Perez", "ana@duocuc.cl", "CLIENTE_REGISTRADO", "2026-11-03T21:15:00");

    @Test
    void el_json_publicado_contiene_los_campos_del_contrato() {
        try (JacksonJsonSerializer<ClienteEvent> serializer = new JacksonJsonSerializer<>()) {
            String json = new String(serializer.serialize("clientes.registro", evento), StandardCharsets.UTF_8);

            for (String campo : List.of("\"clienteId\":3", "\"nombre\":\"Ana Perez\"", "\"email\":\"ana@duocuc.cl\"",
                    "\"tipo\":\"CLIENTE_REGISTRADO\"", "\"ocurridoEn\"")) {
                assertTrue(json.contains(campo), "falta " + campo + " en " + json);
            }
        }
    }

    @Test
    void ida_y_vuelta_serializador_deserializador_conserva_el_evento() {
        try (JacksonJsonSerializer<ClienteEvent> serializer = new JacksonJsonSerializer<>();
                JacksonJsonDeserializer<ClienteEvent> deserializer = new JacksonJsonDeserializer<>(ClienteEvent.class)) {
            byte[] bytes = serializer.serialize("clientes.registro", evento);

            assertEquals(evento, deserializer.deserialize("clientes.registro", bytes));
        }
    }
}
