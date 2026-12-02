#!/usr/bin/env bash
# Restaura un respaldo en la base de datos REAL de Predia. Reemplaza todo lo que haya ahora.
#
#   ./scripts/restaurar.sh respaldos/predia-20261201-021500.dump
#
# Antes de reemplazar nada, saca un respaldo de lo que hay (por si te equivocas de archivo) y pide que escribas SI.
# Para no pedir confirmación (por ejemplo, en una prueba): --si-estoy-seguro
set -euo pipefail
cd "$(dirname "$0")/.."
# shellcheck source=scripts/lib-respaldo.sh
source scripts/lib-respaldo.sh
cargar_entorno

ARCHIVO="${1:-}"
[[ -n "$ARCHIVO" && -f "$ARCHIVO" ]] || { echo "Uso: $0 <archivo.dump> [--si-estoy-seguro]" >&2; exit 1; }
listar < "$ARCHIVO" || { echo "ERROR: ese archivo no es un respaldo válido." >&2; exit 1; }

if [[ "${2:-}" != "--si-estoy-seguro" ]]; then
  echo "Se va a REEMPLAZAR toda la información de «$DB_NAME» con el contenido de $ARCHIVO."
  read -r -p "Escribe SI para continuar: " respuesta
  [[ "$respuesta" == "SI" ]] || { echo "Cancelado."; exit 1; }
fi

echo "Guardando primero lo que hay ahora…"
RESPALDOS_DIR="${RESPALDOS_DIR:-./respaldos}" ./scripts/respaldo.sh

[[ "$MODO" == "docker" ]] && compose stop app
echo "Restaurando…"
restaurar_en "$DB_NAME" < "$ARCHIVO"
[[ "$MODO" == "docker" ]] && compose start app
echo "Listo. Entra a Predia y comprueba que los datos son los esperados."
