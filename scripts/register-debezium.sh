#!/usr/bin/env bash
# Registers the Debezium MongoDB outbox connectors on Kafka Connect.
# Idempotent: PUT /connectors/<name>/config creates or updates the connector.
# Usage: ./scripts/register-debezium.sh   (run from the project root)
set -euo pipefail

cd "$(dirname "$0")/.."

if [ -f .env ]; then
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
fi

CONNECT_URL="${CONNECT_URL:-http://localhost:8083}"

: "${MONGO_STOCK_USER:?MONGO_STOCK_USER is not set}"
: "${MONGO_STOCK_PASSWORD:?MONGO_STOCK_PASSWORD is not set}"
: "${MONGO_ORDERS_USER:?MONGO_ORDERS_USER is not set}"
: "${MONGO_ORDERS_PASSWORD:?MONGO_ORDERS_PASSWORD is not set}"

wait_for_connect() {
  echo "Waiting for Kafka Connect at ${CONNECT_URL}..."
  for _ in $(seq 1 60); do
    if curl -fs "${CONNECT_URL}/connectors" > /dev/null; then
      echo "Kafka Connect is up."
      return 0
    fi
    sleep 3
  done
  echo "Kafka Connect did not become available." >&2
  exit 1
}

# register <name> <json-config>
register() {
  local name="$1" config="$2" status
  status=$(curl -s -o /tmp/debezium_response.json -w "%{http_code}" \
    -X PUT -H "Content-Type: application/json" \
    --data "${config}" "${CONNECT_URL}/connectors/${name}/config")
  if [ "${status}" = "200" ] || [ "${status}" = "201" ]; then
    echo "[OK] ${name} (HTTP ${status})"
  else
    echo "[ERROR] ${name} (HTTP ${status})" >&2
    cat /tmp/debezium_response.json >&2
    echo >&2
    exit 1
  fi
}

wait_for_connect

# stock_db.outbox -> topics by aggregateType (PRODUCT / STOCK)
STOCK_CONFIG=$(cat <<EOF
{
  "connector.class": "io.debezium.connector.mongodb.MongoDbConnector",
  "tasks.max": "1",
  "mongodb.connection.string": "mongodb://${MONGO_STOCK_USER}:${MONGO_STOCK_PASSWORD}@stock_db:27017/?replicaSet=rs0&authSource=admin",
  "topic.prefix": "stock_db",
  "database.include.list": "stock_db",
  "collection.include.list": "stock_db.outbox",
  "capture.mode": "change_streams_update_full",
  "tombstones.on.delete": "false",
  "key.converter": "org.apache.kafka.connect.storage.StringConverter",
  "value.converter": "org.apache.kafka.connect.storage.StringConverter",
  "transforms": "outbox",
  "transforms.outbox.type": "io.debezium.connector.mongodb.transforms.outbox.MongoEventRouter",
  "transforms.outbox.collection.field.event.key": "aggregateId",
  "transforms.outbox.collection.field.event.payload": "body",
  "transforms.outbox.collection.fields.additional.placement": "type:header:eventType",
  "transforms.outbox.route.by.field": "aggregateType",
  "transforms.outbox.route.topic.replacement": "\${routedByValue}"
}
EOF
)

# orders_db.outbox -> single topic stock-orders
ORDERS_CONFIG=$(cat <<EOF
{
  "connector.class": "io.debezium.connector.mongodb.MongoDbConnector",
  "tasks.max": "1",
  "mongodb.connection.string": "mongodb://${MONGO_ORDERS_USER}:${MONGO_ORDERS_PASSWORD}@orders_db:27017/?replicaSet=rs0&authSource=admin",
  "topic.prefix": "orders_db",
  "database.include.list": "orders_db",
  "collection.include.list": "orders_db.outbox",
  "capture.mode": "change_streams_update_full",
  "tombstones.on.delete": "false",
  "key.converter": "org.apache.kafka.connect.storage.StringConverter",
  "value.converter": "org.apache.kafka.connect.storage.StringConverter",
  "transforms": "outbox",
  "transforms.outbox.type": "io.debezium.connector.mongodb.transforms.outbox.MongoEventRouter",
  "transforms.outbox.collection.field.event.key": "aggregateId",
  "transforms.outbox.collection.field.event.payload": "body",
  "transforms.outbox.collection.fields.additional.placement": "type:header:eventType",
  "transforms.outbox.route.by.field": "aggregateType",
  "transforms.outbox.route.topic.regex": "(.*)",
  "transforms.outbox.route.topic.replacement": "stock-orders"
}
EOF
)

register "stock-outbox-connector" "${STOCK_CONFIG}"
register "orders-outbox-connector" "${ORDERS_CONFIG}"

echo "Registered connectors:"
curl -s "${CONNECT_URL}/connectors"
echo