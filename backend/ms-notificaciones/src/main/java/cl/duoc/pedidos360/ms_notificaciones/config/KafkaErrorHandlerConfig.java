package cl.duoc.pedidos360.ms_notificaciones.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.RetryListener;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manejo de errores del consumidor Kafka (ms-notificaciones, topico clientes.registro):
 *
 *  1. Reintentos con backoff exponencial: 3 reintentos, esperando 1 s, 2 s y 4 s (tope 8 s).
 *  2. Si se agotan los reintentos, o el error no es recuperable (IllegalArgumentException = dato invalido,
 *     o un payload que no se pudo deserializar), el evento se publica en el topico "<topico>.DLT"
 *     (Dead Letter Topic) y se registra en el log. Asi un mensaje defectuoso no bloquea la particion
 *     ni se pierde.
 */
@Configuration
public class KafkaErrorHandlerConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlerConfig.class);

    /** Topico de mensajes muertos: mismas particiones que el original (el recoverer conserva la particion). */
    @Bean
    NewTopic clientesRegistroDltTopic(@Value("${app.kafka.topics.clientes-registro}") String name) {
        return TopicBuilder.name(name + ".DLT")
                .partitions(3).replicas(3)
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                // retention.ms: los mensajes fallidos se conservan 14 dias para poder analizarlos
                .config(TopicConfig.RETENTION_MS_CONFIG, "1209600000")
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "2")
                .build();
    }

    @Bean
    DefaultErrorHandler kafkaErrorHandler(@Value("${spring.kafka.bootstrap-servers}") String bootstrap) {
        DeadLetterPublishingRecoverer dlt = new DeadLetterPublishingRecoverer(plantillasDlt(bootstrap),
                (rec, exc) -> new TopicPartition(rec.topic() + ".DLT", rec.partition()));

        // Recoverer: registra en el log y reenvia al DLT.
        DefaultErrorHandler handler = new DefaultErrorHandler((record, ex) -> {
            log.error("Evento enviado a DLT topic={}.DLT particion={} offset={} causa={}",
                    record.topic(), record.partition(), record.offset(), ex.getMessage());
            dlt.accept(record, ex);
        }, backoff());

        // Datos invalidos: reintentar no sirve, van directo al DLT.
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        handler.setRetryListeners(new RetryListener() {
            @Override
            public void failedDelivery(ConsumerRecord<?, ?> record, Exception ex, int deliveryAttempt) {
                log.warn("Reintento {} fallido topic={} particion={} offset={} causa={}",
                        deliveryAttempt, record.topic(), record.partition(), record.offset(), ex.getMessage());
            }
        });
        return handler;
    }

    /** 3 reintentos con espera creciente: 1 s -> 2 s -> 4 s (maximo 8 s). */
    static ExponentialBackOffWithMaxRetries backoff() {
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(3);
        backOff.setInitialInterval(1000L);
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(8000L);
        return backOff;
    }

    /**
     * Plantillas con las que se publica en el DLT:
     *  - byte[]: payloads que no se pudieron deserializar (se reenvian tal cual, sin perder el original).
     *  - Object: eventos validos que fallaron al procesarse (se reenvian como JSON).
     * LinkedHashMap: el orden importa (lo mas especifico primero).
     */
    static Map<Class<?>, KafkaOperations<?, ?>> plantillasDlt(String bootstrap) {
        Map<String, Object> base = new HashMap<>();
        base.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
        base.put(ProducerConfig.ACKS_CONFIG, "all");
        base.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, 5000);
        base.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);

        Map<String, Object> bytesProps = new HashMap<>(base);
        bytesProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
        KafkaTemplate<Object, Object> bytes = new KafkaTemplate<Object, Object>(
                new DefaultKafkaProducerFactory<Object, Object>(bytesProps));

        Map<String, Object> jsonProps = new HashMap<>(base);
        jsonProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JacksonJsonSerializer.class);
        jsonProps.put("spring.json.add.type.headers", false);
        KafkaTemplate<Object, Object> json = new KafkaTemplate<Object, Object>(
                new DefaultKafkaProducerFactory<Object, Object>(jsonProps));

        Map<Class<?>, KafkaOperations<?, ?>> templates = new LinkedHashMap<>();
        templates.put(byte[].class, bytes);
        templates.put(Object.class, json);
        return templates;
    }
}
