#!/usr/bin/env bash
# Operaciones de inspeccion del clúster Kafka de Pedidos360 (3 Zookeeper + 3 brokers en Docker).
#
# Uso:  ./scripts/kafka-ops.sh <comando> [argumentos]
#
#   status                 estado del clúster: contenedores, brokers registrados en Zookeeper,
#                          ensemble de Zookeeper y particiones sin replicar
#   topics                 lista los tópicos
#   describe <topico>      particiones, líder, réplicas e ISR del tópico
#   groups                 lista los consumer groups activos
#   lag [grupo]            lag (mensajes pendientes) por partición; sin argumento, todos los grupos
#   members <grupo>        miembros del grupo y particiones asignadas (verifica la concurrency)
#   dlt                    mensajes acumulados en los tópicos de mensajes fallidos (*.DLT)
#   tail <topico> [n]      primeros n mensajes del tópico, con partición y offset (por defecto 10)
#   help                   esta ayuda
#
# Requisitos: Docker y el clúster levantado (docker compose -f docker-compose.kafka.yml up -d).
# Se ejecuta dentro del contenedor del broker, por eso usa la dirección interna kafka1:29092.
# Variables opcionales: KAFKA_CONTAINER (por defecto kafka1), BOOTSTRAP (por defecto kafka1:29092).

set -euo pipefail

KAFKA_CONTAINER="${KAFKA_CONTAINER:-kafka1}"
BOOTSTRAP="${BOOTSTRAP:-kafka1:29092}"

k() { docker exec "$KAFKA_CONTAINER" "$@"; }

check_docker() {
  command -v docker >/dev/null 2>&1 || { echo "ERROR: docker no esta instalado o no esta en el PATH" >&2; exit 1; }
  docker ps --format '{{.Names}}' | grep -qx "$KAFKA_CONTAINER" \
    || { echo "ERROR: el contenedor '$KAFKA_CONTAINER' no esta corriendo (docker compose -f docker-compose.kafka.yml up -d)" >&2; exit 1; }
}

titulo() { printf '\n=== %s ===\n' "$1"; }

cmd_status() {
  titulo "Contenedores"
  docker ps --filter "name=zookeeper" --filter "name=kafka" --format 'table {{.Names}}\t{{.Status}}\t{{.Ports}}'

  titulo "Brokers registrados en Zookeeper (se esperan [1, 2, 3])"
  k zookeeper-shell zookeeper1:2181 ls /brokers/ids 2>/dev/null | tail -n 1

  titulo "Ensemble Zookeeper (cada nodo debe responder)"
  for z in zookeeper1 zookeeper2 zookeeper3; do
    if k zookeeper-shell "$z:2181" ls / >/dev/null 2>&1; then echo "$z: OK"; else echo "$z: SIN RESPUESTA"; fi
  done

  titulo "Brokers (API versions)"
  k kafka-broker-api-versions --bootstrap-server "$BOOTSTRAP" | grep -E '^[a-z0-9.]+:[0-9]+ \(id: [0-9]+' || true

  titulo "Particiones sin replicar completamente (vacio = sano)"
  k kafka-topics --bootstrap-server "$BOOTSTRAP" --describe --under-replicated-partitions
  echo "(fin)"

  titulo "Particiones sin lider (vacio = sano)"
  k kafka-topics --bootstrap-server "$BOOTSTRAP" --describe --unavailable-partitions
  echo "(fin)"
}

cmd_topics()   { k kafka-topics --bootstrap-server "$BOOTSTRAP" --list; }
cmd_describe() { [ $# -ge 1 ] || { echo "Uso: describe <topico>" >&2; exit 1; }
                 k kafka-topics --bootstrap-server "$BOOTSTRAP" --describe --topic "$1"; }
cmd_groups()   { k kafka-consumer-groups --bootstrap-server "$BOOTSTRAP" --list; }

cmd_lag() {
  if [ $# -ge 1 ]; then
    k kafka-consumer-groups --bootstrap-server "$BOOTSTRAP" --describe --group "$1"
  else
    k kafka-consumer-groups --bootstrap-server "$BOOTSTRAP" --describe --all-groups
  fi
}

cmd_members() { [ $# -ge 1 ] || { echo "Uso: members <grupo>" >&2; exit 1; }
                k kafka-consumer-groups --bootstrap-server "$BOOTSTRAP" --describe --group "$1" --members --verbose; }

cmd_dlt() {
  titulo "Tópicos DLT"
  local topics
  topics=$(k kafka-topics --bootstrap-server "$BOOTSTRAP" --list | grep '\.DLT$' || true)
  if [ -z "$topics" ]; then echo "No hay topicos DLT todavia (se crean al arrancar ms-productos / ms-notificaciones)."; return; fi
  for t in $topics; do
    echo "--- $t (offsets finales por particion = mensajes fallidos acumulados)"
    k kafka-get-offsets --bootstrap-server "$BOOTSTRAP" --topic "$t" 2>/dev/null \
      || k kafka-run-class kafka.tools.GetOffsetShell --broker-list "$BOOTSTRAP" --topic "$t" --time -1
  done
}

cmd_tail() {
  [ $# -ge 1 ] || { echo "Uso: tail <topico> [n]" >&2; exit 1; }
  k kafka-console-consumer --bootstrap-server "$BOOTSTRAP" --topic "$1" --from-beginning \
    --max-messages "${2:-10}" --timeout-ms 8000 \
    --property print.partition=true --property print.offset=true --property print.key=true
}

main() {
  local cmd="${1:-help}"; shift || true
  case "$cmd" in
    help|-h|--help) sed -n '2,20p' "$0" | sed 's/^# \{0,1\}//'; return ;;
  esac
  check_docker
  case "$cmd" in
    status)  cmd_status ;;
    topics)  cmd_topics ;;
    describe) cmd_describe "$@" ;;
    groups)  cmd_groups ;;
    lag)     cmd_lag "$@" ;;
    members) cmd_members "$@" ;;
    dlt)     cmd_dlt ;;
    tail)    cmd_tail "$@" ;;
    *) echo "Comando desconocido: $cmd" >&2; echo "Use: $0 help" >&2; exit 1 ;;
  esac
}

main "$@"
