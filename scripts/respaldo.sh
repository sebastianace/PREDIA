#!/usr/bin/env bash
# Respaldo de la base de datos de Predia (todo lo que Predia guarda está ahí: clientes, inmuebles, negocios, fotos, usuarios).
#
#   ./scripts/respaldo.sh
#
# Variables opcionales:
#   RESPALDOS_DIR     carpeta de destino (por defecto ./respaldos)
#   RETENER_DIAS      días que se guardan los respaldos diarios (14)
#   RETENER_MENSUALES días que se guardan los del día 1 de cada mes (190, unos seis meses)
#   COPIA_REMOTA      destino de rclone para sacar una copia del servidor, p. ej. «b2:predia-respaldos»
#   AVISO_URL         enlace de un monitor tipo Healthchecks.io: se llama solo si el respaldo salió bien, y así
#                     te avisan si un día deja de hacerse
#   MODO=local        usar pg_dump del equipo en vez de Docker (ver scripts/lib-respaldo.sh)
#
# Prográmalo cada noche con cron:  15 2 * * * cd /opt/predia && ./scripts/respaldo.sh >> /var/log/predia-respaldo.log 2>&1
set -euo pipefail
cd "$(dirname "$0")/.."
# shellcheck source=scripts/lib-respaldo.sh
source scripts/lib-respaldo.sh
cargar_entorno

DESTINO="${RESPALDOS_DIR:-./respaldos}"
RETENER_DIAS="${RETENER_DIAS:-14}"
RETENER_MENSUALES="${RETENER_MENSUALES:-190}"
mkdir -p "$DESTINO"
chmod 700 "$DESTINO"   # los respaldos tienen datos personales: solo el dueño de la carpeta los lee

SELLO="$(date +%Y%m%d-%H%M%S)"
ARCHIVO="$DESTINO/predia-$SELLO.dump"
PARCIAL="$ARCHIVO.parcial"

echo "[$(date '+%F %T')] Respaldando la base «$DB_NAME»…"
trap 'rm -f "$PARCIAL"' EXIT
volcar > "$PARCIAL"

# Un respaldo que no se puede leer no sirve: se comprueba antes de darlo por bueno.
if [[ ! -s "$PARCIAL" ]] || ! listar < "$PARCIAL"; then
  echo "ERROR: el respaldo salió vacío o dañado; no se guardó." >&2
  exit 1
fi
mv "$PARCIAL" "$ARCHIVO"
chmod 600 "$ARCHIVO"
echo "[$(date '+%F %T')] Respaldo listo: $ARCHIVO ($(du -h "$ARCHIVO" | cut -f1))"

# Rotación: los diarios se borran a los RETENER_DIAS; los del día 1 de cada mes duran más.
find "$DESTINO" -maxdepth 1 -name 'predia-*.dump' ! -name 'predia-??????01-*' -mtime +"$RETENER_DIAS" -print -delete
find "$DESTINO" -maxdepth 1 -name 'predia-??????01-*.dump' -mtime +"$RETENER_MENSUALES" -print -delete

if [[ -n "${COPIA_REMOTA:-}" ]]; then
  command -v rclone >/dev/null || { echo "ERROR: COPIA_REMOTA está definida pero falta rclone." >&2; exit 1; }
  rclone copy "$ARCHIVO" "$COPIA_REMOTA" && echo "[$(date '+%F %T')] Copia enviada a $COPIA_REMOTA"
fi

if [[ -n "${AVISO_URL:-}" ]]; then
  curl -fsS -m 10 --retry 3 "$AVISO_URL" > /dev/null || echo "Aviso: no se pudo llamar a AVISO_URL." >&2
fi
