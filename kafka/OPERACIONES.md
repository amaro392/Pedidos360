# Operación del clúster Kafka (comandos y script)

Todos los comandos se ejecutan dentro del contenedor del broker (`kafka1`), por eso usan la dirección interna
`kafka1:29092`. Funcionan igual en PowerShell, CMD, Git Bash y Linux (solo requieren Docker).

## Script `scripts/kafka-ops.sh`

```bash
cd kafka
./scripts/kafka-ops.sh status          # contenedores, brokers en Zookeeper, ensemble, particiones sin replicar
./scripts/kafka-ops.sh topics          # lista de tópicos
./scripts/kafka-ops.sh describe pedidos.ventas
./scripts/kafka-ops.sh groups          # consumer groups activos
./scripts/kafka-ops.sh lag             # lag de todos los grupos
./scripts/kafka-ops.sh lag productos-analitica
./scripts/kafka-ops.sh members productos-analitica   # miembros y particiones asignadas (concurrency)
./scripts/kafka-ops.sh dlt             # mensajes acumulados en los *.DLT
./scripts/kafka-ops.sh tail pedidos.ventas 5
```

En Windows se ejecuta desde Git Bash o WSL. Sin bash, usar directamente los comandos de abajo.

## Comandos equivalentes (sin script)

| Qué verificar | Comando |
|---|---|
| Contenedores arriba | `docker ps --filter "name=zookeeper" --filter "name=kafka"` |
| Brokers registrados (esperado `[1, 2, 3]`) | `docker exec kafka1 zookeeper-shell zookeeper1:2181 ls /brokers/ids` |
| Un nodo de Zookeeper responde | `docker exec kafka1 zookeeper-shell zookeeper2:2181 ls /` |
| Brokers vivos | `docker exec kafka1 kafka-broker-api-versions --bootstrap-server kafka1:29092` |
| Particiones sin replicar (vacío = sano) | `docker exec kafka1 kafka-topics --bootstrap-server kafka1:29092 --describe --under-replicated-partitions` |
| Listar tópicos | `docker exec kafka1 kafka-topics --bootstrap-server kafka1:29092 --list` |
| Detalle de un tópico | `docker exec kafka1 kafka-topics --bootstrap-server kafka1:29092 --describe --topic pedidos.ventas` |
| Configuración del tópico (`retention.ms`, `cleanup.policy`) | `docker exec kafka1 kafka-configs --bootstrap-server kafka1:29092 --describe --entity-type topics --entity-name pedidos.ventas` |
| **Consumer groups activos** | `docker exec kafka1 kafka-consumer-groups --bootstrap-server kafka1:29092 --list` |
| **Lag de un grupo** (columna `LAG`) | `docker exec kafka1 kafka-consumer-groups --bootstrap-server kafka1:29092 --describe --group productos-analitica` |
| Lag de todos los grupos | `docker exec kafka1 kafka-consumer-groups --bootstrap-server kafka1:29092 --describe --all-groups` |
| Miembros / particiones asignadas | `docker exec kafka1 kafka-consumer-groups --bootstrap-server kafka1:29092 --describe --group productos-analitica --members --verbose` |
| Leer mensajes de un tópico | `docker exec kafka1 kafka-console-consumer --bootstrap-server kafka1:29092 --topic pedidos.ventas --from-beginning --max-messages 5` |
| Mensajes fallidos (DLT) | `docker exec kafka1 kafka-console-consumer --bootstrap-server kafka1:29092 --topic pedidos.ventas.DLT --from-beginning --max-messages 5 --timeout-ms 8000` |

## Cómo leer el lag

`kafka-consumer-groups --describe` muestra por partición `CURRENT-OFFSET` (hasta dónde leyó el grupo),
`LOG-END-OFFSET` (último mensaje del tópico) y `LAG` (la diferencia). Lag 0 = el consumidor está al día; un lag que
crece indica que el consumidor es más lento que el productor o que está detenido. Con `concurrency = 3`, el grupo
`productos-analitica` debe mostrar 3 consumidores (uno por partición de `pedidos.ventas`) cuando el servicio está
levantado.

La misma información está disponible por REST en `ms-kafka-admin`: `GET /api/consumer-groups`,
`GET /api/consumer-groups/{id}` y `GET /api/consumer-groups/{id}/lag`.
