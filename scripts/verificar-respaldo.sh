#!/usr/bin/env bash
# Prueba que un respaldo SÍ se puede restaurar, sin tocar la base real: lo restaura en una base temporal, cuenta las
# filas de las tablas principales y la borra. Hazlo al menos una vez al mes: un respaldo que nunca se probó no es un respaldo.
#
#   ./scripts/verificar-respaldo.sh respaldos/predia-20261201-021500.dump
set -euo pipefail
cd "$(dirname "$0")/.."
# shellcheck source=scripts/lib-respaldo.sh
source scripts/lib-respaldo.sh
cargar_entorno

ARCHIVO="${1:-}"
[[ -n "$ARCHIVO" && -f "$ARCHIVO" ]] || { echo "Uso: $0 <archivo.dump>" >&2; exit 1; }

TEMPORAL="predia_verificacion_$$"
limpiar() { sql postgres "DROP DATABASE IF EXISTS $TEMPORAL" >/dev/null 2>&1 || true; }
trap limpiar EXIT

sql postgres "CREATE DATABASE $TEMPORAL" >/dev/null
echo "Restaurando $ARCHIVO en una base temporal…"
restaurar_en "$TEMPORAL" < "$ARCHIVO"

echo "Filas por tabla principal:"
fallo=0
for tabla in inmobiliaria usuario inmueble cliente negocio propietario documento; do
  if n="$(sql "$TEMPORAL" "SELECT count(*) FROM $tabla" 2>/dev/null)"; then
    printf '  %-14s %s\n' "$tabla" "$n"
  else
    printf '  %-14s NO EXISTE\n' "$tabla"; fallo=1
  fi
done
[[ $fallo -eq 0 ]] || { echo "ERROR: faltan tablas: este respaldo no parece de Predia." >&2; exit 1; }
echo "OK: el respaldo se restaura y tiene las tablas de Predia."
