#!/bin/sh
set -eu

SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
PROJECT_ROOT=$(CDPATH= cd -- "$SCRIPT_DIR/.." && pwd)
ENVIRONMENT=${1:-}

if [ -z "$ENVIRONMENT" ]; then
  echo "Usage: $0 <dev|prod> <docker compose arguments...>" >&2
  exit 1
fi
shift

if [ "$#" -eq 0 ]; then
  echo "Usage: $0 <dev|prod> <docker compose arguments...>" >&2
  exit 1
fi

case "$ENVIRONMENT" in
  dev)
    COMPOSE_FILE="$SCRIPT_DIR/docker-compose.dev.yml"
    EXPECTED_DATABASE=budlog_dev
    DATABASE_KEY=POSTGRESQL_DATABASE
    ;;
  prod)
    COMPOSE_FILE="$SCRIPT_DIR/docker-compose.yml"
    EXPECTED_DATABASE=budlog
    DATABASE_KEY=POSTGRESQL_PROD_DATABASE
    ;;
  *)
    echo "Unknown environment: $ENVIRONMENT (expected dev or prod)" >&2
    exit 1
    ;;
esac

ENV_FILE=${BUDLOG_ENV_FILE:-"$PROJECT_ROOT/.env"}
if [ ! -f "$ENV_FILE" ]; then
  echo "Environment file not found: $ENV_FILE" >&2
  exit 1
fi

if ! command -v jq >/dev/null 2>&1; then
  echo "jq is required to validate the Compose database target" >&2
  exit 1
fi

# Both services can inherit the same wrong database name. Check against the selected environment.
for arg in "$@"; do
  case "$arg" in
    logs|exec|run) break ;;
    -f*|-p*|--file|--file=*|--project-name|--project-name=*|--project-directory|--project-directory=*|--env-file|--env-file=*)
      echo "Compose project, file and environment are selected by compose.sh" >&2
      exit 1
      ;;
  esac
done
set -- docker compose --project-directory "$SCRIPT_DIR" --env-file "$ENV_FILE" -f "$COMPOSE_FILE" "$@"
if ! docker compose --project-directory "$SCRIPT_DIR" --env-file "$ENV_FILE" -f "$COMPOSE_FILE" \
  --profile tools config --format json | jq -e -s \
  --arg profile "$ENVIRONMENT" --arg key "$DATABASE_KEY" --arg database "$EXPECTED_DATABASE" '
    length == 1 and (.[0] |
      .name == ("budlog-" + $profile) and
      .services["db-tools"].environment.PGDATABASE == $database and
      (.services.server.environment |
        .SPRING_PROFILES_ACTIVE == $profile and .[$key] == $database and
        ([.DB_URL, .SPRING_DATASOURCE_URL, .SPRING_FLYWAY_URL, .SPRING_APPLICATION_JSON]
          | all(. == null))))
  ' >/dev/null; then
  echo "Invalid Compose target for $ENVIRONMENT: expected database $EXPECTED_DATABASE and no datasource overrides" >&2
  exit 1
fi

exec "$@"
