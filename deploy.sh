#!/bin/bash
# Despliegue en la EC2: Oracle, scripts SQL, RabbitMQ y microservicios
set -e
cd "$(dirname "$0")"
set -a; . ./.env; set +a

# Retira el despliegue de la sumativa anterior si sigue activo
if docker ps -a --format '{{.Names}}' | grep -qx tickets-api; then
  docker rm -f tickets-api oracle-db rabbitmq
fi

docker compose up -d oracle-db rabbitmq
echo "Esperando a Oracle..."
until [ "$(docker inspect -f '{{.State.Health.Status}}' oracle-db)" = "healthy" ]; do sleep 5; done

for script in db/*.sql; do
  echo "Ejecutando $script"
  docker exec -i oracle-db sqlplus -s "$DB_USERNAME/$DB_PASSWORD@FREEPDB1" < "$script"
done

docker compose up -d --build ms-eventos ms-bff
docker image prune -f
docker compose ps
