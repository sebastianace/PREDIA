#!/usr/bin/env bash
# Da de alta a una inmobiliaria cliente: crea la inmobiliaria y a su administrador. El administrador queda SIN contraseña:
# el comando escribe un enlace (vale 72 horas) que se le envía para que cree la suya. Ninguna contraseña viaja por aquí.
#
#   ./scripts/alta-inmobiliaria.sh --nombre "Inmobiliaria Los Cobos" --nit 900123456 --ciudad Bucaramanga \
#       --admin-nombre "Ana Gómez" --admin-email ana@loscobos.co
#
# Cada inmobiliaria ve solo sus datos: sus clientes, inmuebles, negocios y usuarios no se mezclan con los de otra.
set -euo pipefail
cd "$(dirname "$0")/.."

NOMBRE=""; NIT=""; CIUDAD="Bucaramanga"; ADMIN_NOMBRE=""; ADMIN_EMAIL=""
while [[ $# -gt 0 ]]; do
  case "$1" in
    --nombre) NOMBRE="${2:-}"; shift 2 ;;
    --nit) NIT="${2:-}"; shift 2 ;;
    --ciudad) CIUDAD="${2:-}"; shift 2 ;;
    --admin-nombre) ADMIN_NOMBRE="${2:-}"; shift 2 ;;
    --admin-email) ADMIN_EMAIL="${2:-}"; shift 2 ;;
    *) echo "Opción desconocida: $1" >&2; exit 1 ;;
  esac
done
[[ -n "$NOMBRE" && -n "$ADMIN_NOMBRE" && -n "$ADMIN_EMAIL" ]] || {
  echo "Faltan datos. Uso: $0 --nombre \"...\" [--nit ...] [--ciudad ...] --admin-nombre \"...\" --admin-email correo@..." >&2; exit 1; }

ARCHIVO_ENTORNO="${ARCHIVO_ENTORNO:-.env.production}"
[[ -f "$ARCHIVO_ENTORNO" ]] || { echo "Falta $ARCHIVO_ENTORNO (ejecuta el script desde la carpeta de Predia)." >&2; exit 1; }

# Se levanta un contenedor de un solo uso con la misma configuración, sin servidor web (--spring.main.web-application-type=none):
# crea la inmobiliaria, escribe el enlace y termina. La aplicación que está corriendo no se toca ni se reinicia.
docker compose --env-file "$ARCHIVO_ENTORNO" -f docker-compose.prod.yml run --rm --no-deps -T app \
  --spring.main.web-application-type=none \
  --predia.alta.activa=true \
  --predia.alta.nombre="$NOMBRE" \
  --predia.alta.nit="$NIT" \
  --predia.alta.ciudad="$CIUDAD" \
  --predia.alta.admin-nombre="$ADMIN_NOMBRE" \
  --predia.alta.admin-email="$ADMIN_EMAIL" 2>&1 | grep -v -E '^\s*(at |[0-9]{4}-[0-9]{2}-[0-9]{2}T)' || true
