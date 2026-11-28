package cl.duoc.pedidos360.ms_notificaciones.messaging.cliente;

import cl.duoc.pedidos360.events.ClienteEvent;
import cl.duoc.pedidos360.ms_notificaciones.service.NotificacionService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ClienteEventConsumerTest {

    private final NotificacionService service = mock(NotificacionService.class);
    private final ClienteEventConsumer consumer = new ClienteEventConsumer(service);

    @Test
    void clienteRegistrado_delega_en_el_servicio() {
        ClienteEvent ev = new ClienteEvent(1L, "Ana", "ana@duocuc.cl", "CLIENTE_REGISTRADO", "x");

        consumer.onClienteRegistrado(ev);

        verify(service).registrarBienvenida(ev);
    }

    @Test
    void si_el_servicio_rechaza_el_evento_la_excepcion_llega_al_error_handler() {
        ClienteEvent ev = new ClienteEvent(1L, "Ana", " ", "CLIENTE_REGISTRADO", "x");
        when(service.registrarBienvenida(ev)).thenThrow(new IllegalArgumentException("email vacio"));

        assertThrows(IllegalArgumentException.class, () -> consumer.onClienteRegistrado(ev));
    }
}
