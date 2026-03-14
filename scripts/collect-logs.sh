#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LOG_DIR="${ROOT_DIR}/logs"
TIMESTAMP="$(date +"%Y%m%d-%H%M%S")"
SERVICES=(
  api-gateway
  user-service
  product-service
  cart-service
  order-service
  payment-service
  notification-service
  mysql
  redis
  kafka
  zookeeper
  mailhog
)

mkdir -p "${LOG_DIR}"

echo "Collecting Docker Compose logs into ${LOG_DIR}"

docker compose -f "${ROOT_DIR}/docker-compose.yml" ps > "${LOG_DIR}/compose-ps-${TIMESTAMP}.log" 2>&1 || true
docker compose -f "${ROOT_DIR}/docker-compose.yml" logs --no-color > "${LOG_DIR}/compose-all-${TIMESTAMP}.log" 2>&1 || true

for service in "${SERVICES[@]}"; do
  docker compose -f "${ROOT_DIR}/docker-compose.yml" logs --no-color "${service}" \
    > "${LOG_DIR}/${service}-${TIMESTAMP}.log" 2>&1 || true
done

echo "Saved:"
echo "  ${LOG_DIR}/compose-ps-${TIMESTAMP}.log"
echo "  ${LOG_DIR}/compose-all-${TIMESTAMP}.log"
for service in "${SERVICES[@]}"; do
  echo "  ${LOG_DIR}/${service}-${TIMESTAMP}.log"
done
