#!/usr/bin/env bash
set -euo pipefail

SHA="${1:?usage: deploy.sh <commit-sha>}"
REPO="${REPO:-idea-Pinion/HaruIt-Server}"
APP_DIR="${APP_DIR:-/opt/haruit}"
RAW="https://raw.githubusercontent.com/${REPO}/${SHA}/docker"
COMPOSE=(docker compose -f docker-compose.yml)
HEALTH_URL="http://127.0.0.1:8080/actuator/health/readiness"

cd "$APP_DIR"

if [ ! -f .env ]; then
  echo "[deploy] ${APP_DIR}/.env 가 없습니다. docker/.env.example을 참고해 먼저 작성하세요." >&2
  exit 1
fi

echo "[deploy] compose 파일 갱신 (${SHA})"
mkdir -p caddy
cp -f docker-compose.yml docker-compose.yml.prev 2>/dev/null || true
cp -f caddy/Caddyfile caddy/Caddyfile.prev 2>/dev/null || true
curl -fsSL "${RAW}/docker-compose.yml" -o docker-compose.yml
curl -fsSL "${RAW}/caddy/Caddyfile" -o caddy/Caddyfile

PREV_TAG="$(grep -E '^IMAGE_TAG=' .env | cut -d= -f2- || true)"
set_tag() {
  if grep -qE '^IMAGE_TAG=' .env; then
    sed -i "s/^IMAGE_TAG=.*/IMAGE_TAG=$1/" .env
  else
    echo "IMAGE_TAG=$1" >> .env
  fi
}

wait_ready() {
  for _ in $(seq 1 36); do
    if curl -fsS "$HEALTH_URL" > /dev/null; then
      return 0
    fi
    sleep 5
  done
  return 1
}

rollback() {
  echo "[deploy] 실패 → 롤백" >&2
  "${COMPOSE[@]}" logs --tail 100 app >&2 || true
  cp -f docker-compose.yml.prev docker-compose.yml 2>/dev/null || true
  cp -f caddy/Caddyfile.prev caddy/Caddyfile 2>/dev/null || true
  if [ -n "$PREV_TAG" ] && [ "$PREV_TAG" != "$SHA" ]; then
    set_tag "$PREV_TAG"
    "${COMPOSE[@]}" up -d --remove-orphans || true
    "${COMPOSE[@]}" exec -T caddy caddy reload --config /etc/caddy/Caddyfile || true
    wait_ready && echo "[deploy] ${PREV_TAG}로 롤백 완료" >&2
  fi
  exit 1
}

echo "[deploy] IMAGE_TAG ${PREV_TAG:-<none>} -> ${SHA}"
IMAGE_TAG="$SHA" "${COMPOSE[@]}" pull app || rollback
set_tag "$SHA"
"${COMPOSE[@]}" up -d --remove-orphans || rollback
"${COMPOSE[@]}" exec -T caddy caddy reload --config /etc/caddy/Caddyfile || true

wait_ready || rollback
echo "[deploy] readiness UP"
docker image prune -f > /dev/null
