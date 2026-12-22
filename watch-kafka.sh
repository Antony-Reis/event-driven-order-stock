#!/usr/bin/env bash
set -euo pipefail

CONTAINER="${KAFKA_CONTAINER:-kafka}"
BOOTSTRAP="${KAFKA_BOOTSTRAP:-localhost:9092}"
KAFKA_BIN="/opt/kafka/bin"

FROM_BEGINNING=""
TOPICS=()
WATCH_ALL=false

for arg in "$@"; do
  case "$arg" in
    --from-beginning|-b)
      FROM_BEGINNING="--from-beginning"
      ;;
    --all|-a)
      WATCH_ALL=true
      ;;
    --help|-h)
      cat <<'EOF'
Uso: ./watch-kafka.sh [opções] [topico1 topico2 ...]

Opções:
  -b, --from-beginning   Lê mensagens desde o início dos tópicos
  -a, --all              Escuta todos os tópicos (exceto internos __*)
  -h, --help             Mostra esta ajuda

Variáveis de ambiente:
  KAFKA_CONTAINER        Nome do container Docker (padrão: kafka)
  KAFKA_BOOTSTRAP        Endereço do broker (padrão: localhost:9092)

Exemplos:
  ./watch-kafka.sh                        # Monitora order, product e stock em tempo real
  ./watch-kafka.sh -b                     # Monitora order, product e stock desde o início
  ./watch-kafka.sh product stock          # Monitora apenas product e stock
  ./watch-kafka.sh -b --all               # Monitora todos os tópicos desde o início
EOF
      exit 0
      ;;
    *)
      TOPICS+=("$arg")
      ;;
  esac
done

# Evita conversão de caminhos /opt/... no Git Bash (Windows)
export MSYS_NO_PATHCONV=1

if ! docker ps --format '{{.Names}}' | grep -qx "$CONTAINER"; then
  echo "Erro: container '$CONTAINER' não está em execução." >&2
  exit 1
fi

echo "=================================================="
echo " Container : $CONTAINER"
echo " Broker    : $BOOTSTRAP"
echo " Tópicos disponíveis:"
docker exec "$CONTAINER" "$KAFKA_BIN/kafka-topics.sh" \
  --bootstrap-server "$BOOTSTRAP" --list | sed 's/^/   - /'
echo "=================================================="

if $WATCH_ALL; then
  INCLUDE_REGEX='^(?!__).*'
  echo "Escutando TODOS os tópicos (não internos)... (Ctrl+C para sair)"
elif [[ ${#TOPICS[@]} -eq 0 ]]; then
  TOPICS=("order" "product" "stock")
  INCLUDE_REGEX=$(IFS='|'; echo "^(${TOPICS[*]})$")
  echo "Escutando tópicos: ${TOPICS[*]} ... (Ctrl+C para sair)"
else
  INCLUDE_REGEX=$(IFS='|'; echo "^(${TOPICS[*]})$")
  echo "Escutando tópicos: ${TOPICS[*]} ... (Ctrl+C para sair)"
fi

echo ""

CMD=(
  docker exec -i "$CONTAINER" "$KAFKA_BIN/kafka-console-consumer.sh"
  --bootstrap-server "$BOOTSTRAP"
  --include "$INCLUDE_REGEX"
  --formatter kafka.tools.DefaultMessageFormatter
  --property print.timestamp=true
  --property print.topic=true
  --property print.partition=true
  --property print.offset=true
  --property print.headers=true
  --property print.key=true
  --property print.value=true
  --property headers.separator=", "
  --property key.separator=" | KEY: "
  --property line.separator=$'\n--------------------------------------------------\n'
)

if [[ -n "$FROM_BEGINNING" ]]; then
  CMD+=("$FROM_BEGINNING")
fi

exec "${CMD[@]}"
