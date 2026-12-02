#!/usr/bin/env bash
# Respaldo de Predia en casa: hace el respaldo de la base y, si defines COPIA_EXTERNA, deja una copia en esa carpeta
# (una USB, o la carpeta de Google Drive / OneDrive de tu computador). Un respaldo que vive solo en el mismo computador no protege
# de un daño del computador.
#
#   COPIA_EXTERNA="/Volumes/USB/predia" ./casa/respaldar.sh
#
# En Windows, ábrelo desde «Git Bash» (viene con Git para Windows), por ejemplo:
#   COPIA_EXTERNA="/d/predia" ./casa/respaldar.sh
set -euo pipefail
cd "$(dirname "$0")/.."

export ARCHIVO_ENTORNO=.env.casa
export COMPOSE_ARCHIVO=docker-compose.casa.yml
DESTINO="${RESPALDOS_DIR:-./respaldos}"
export RESPALDOS_DIR="$DESTINO"

./scripts/respaldo.sh

if [[ -n "${COPIA_EXTERNA:-}" ]]; then
  [[ -d "$COPIA_EXTERNA" ]] || { echo "ERROR: no existe la carpeta COPIA_EXTERNA ($COPIA_EXTERNA). ¿Está conectada la USB?" >&2; exit 1; }
  ULTIMO="$(ls -1t "$DESTINO"/predia-*.dump | head -1)"
  cp "$ULTIMO" "$COPIA_EXTERNA"/
  echo "Copia externa lista: $COPIA_EXTERNA/$(basename "$ULTIMO")"
else
  echo "Aviso: no definiste COPIA_EXTERNA; el respaldo quedó solo en este computador."
fi
