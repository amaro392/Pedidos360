package cl.duoc.pedidos360.msclientes.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Declara el topico "clientes.registro" con sus parametros de administracion explicitos.
 * KafkaAdmin lo crea al arrancar si no existe.
 */
@Configuration
public class KafkaTopicConfig {

    @Bean
    NewTopic clientesRegistroTopic(@Value("${app.kafka.topics.clientes-registro}") String name) {
        return TopicBuilder.name(name)
                .partitions(3).replicas(3)
                // "compact,delete": conserva el ultimo evento por cliente (clave) y borra lo que supere la retencion
                .config(TopicConfig.CLEANUP_POLICY_CONFIG,
                        TopicConfig.CLEANUP_POLICY_COMPACT + "," + TopicConfig.CLEANUP_POLICY_DELETE)
                // retention.ms: tiempo que se guarda el evento (30 dias)
                .config(TopicConfig.RETENTION_MS_CONFIG, "2592000000")
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "2")
                .build();
    }
}
