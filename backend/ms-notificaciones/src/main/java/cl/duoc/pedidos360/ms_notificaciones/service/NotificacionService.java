package cl.duoc.pedidos360.ms_notificaciones.service;

import cl.duoc.pedidos360.events.ClienteEvent;
import cl.duoc.pedidos360.ms_notificaciones.entity.Notificacion;
import cl.duoc.pedidos360.ms_notificaciones.repository.NotificacionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificacionService {

    @Autowired
    private NotificacionRepository repository;

    public List<Notificacion> listar() {
        return repository.findAll();
    }

    public Notificacion buscarPorId(Long id) {
        return repository.findById(id).orElse(null);
    }

    public List<Notificacion> buscarPorDestinatario(String email) {
        return repository.findByDestinatarioEmail(email);
    }

    public List<Notificacion> buscarPorPedido(Long pedidoId) {
        return repository.findByPedidoId(pedidoId);
    }

    // Simula el envio: en esta etapa solo persiste el registro con estado ENVIADA.
    // Mas adelante aqui se puede integrar un proveedor real (SES, SMTP, etc).
    public Notificacion enviar(Notificacion notificacion) {
        if (notificacion.getEstado() == null) {
            notificacion.setEstado("ENVIADA");
        }
        return repository.save(notificacion);
    }

    /**
     * Genera la notificacion de bienvenida de un cliente recien registrado (evento Kafka clientes.registro).
     * Valida el evento: si es invalido lanza IllegalArgumentException, que el error handler del consumidor
     * trata como "no reintentable" y envia directo al DLT.
     */
    public Notificacion registrarBienvenida(ClienteEvent ev) {
        if (ev == null) {
            throw new IllegalArgumentException("evento de cliente nulo");
        }
        if (ev.email() == null || ev.email().isBlank()) {
            throw new IllegalArgumentException("email vacio en evento de cliente");
        }
        String nombre = (ev.nombre() == null || ev.nombre().isBlank()) ? "cliente" : ev.nombre();
        Notificacion n = new Notificacion();
        n.setDestinatarioEmail(ev.email());
        n.setTipo("CLIENTE_REGISTRADO");
        n.setAsunto("Bienvenido a Pedidos360");
        n.setMensaje("Hola " + nombre + ", tu cuenta fue registrada correctamente en Pedidos360.");
        return enviar(n);
    }

    public void eliminar(Long id) {
        repository.deleteById(id);
    }
}
