package cl.duoc.pedidos360.ms_notificaciones.messaging.cliente;

import cl.duoc.pedidos360.events.ClienteEvent;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Contrato del topico clientes.registro (lado consumidor): el JSON que publica ms-clientes (ver README)
 * se deserializa al record ClienteEvent que usa el consumidor.
 */
class ClienteEventContractTest {

    private static final String JSON_DEL_CONTRATO = """
            {"clienteId":3,"nombre":"Ana Perez","email":"ana@duocuc.cl","tipo":"CLIENTE_REGISTRADO",
             "ocurridoEn":"2026-11-03T21:15:00.123"}""";

    @Test
    void el_json_del_productor_se_deserializa_al_dto_del_consumidor() {
        try (JacksonJsonDeserializer<ClienteEvent> deserializer = new JacksonJsonDeserializer<>(ClienteEvent.class)) {
            ClienteEvent ev = deserializer.deserialize("clientes.registro", JSON_DEL_CONTRATO.getBytes(StandardCharsets.UTF_8));

            assertEquals(3L, ev.clienteId());
            assertEquals("Ana Perez", ev.nombre());
            assertEquals("ana@duocuc.cl", ev.email());
            assertEquals("CLIENTE_REGISTRADO", ev.tipo());
        }
    }

    @Test
    void un_payload_que_no_es_json_no_se_puede_deserializar() {
        try (JacksonJsonDeserializer<ClienteEvent> deserializer = new JacksonJsonDeserializer<>(ClienteEvent.class)) {
            assertThrows(RuntimeException.class,
                    () -> deserializer.deserialize("clientes.registro", "no-es-json".getBytes(StandardCharsets.UTF_8)));
        }
    }
}
