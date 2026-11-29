# Funciones comunes de los scripts de respaldo. No se ejecuta directamente: lo cargan los demás con «source».
#
# MODO=docker (por defecto): usa la base de datos del docker-compose.prod.yml.
# MODO=local: usa pg_dump y pg_restore del equipo, con las variables PGHOST, PGPORT, PGUSER, PGPASSWORD y PGDATABASE.

MODO="${MODO:-docker}"
ARCHIVO_ENTORNO="${ARCHIVO_ENTORNO:-.env.production}"
COMPOSE_ARCHIVO="${COMPOSE_ARCHIVO:-docker-compose.prod.yml}"

cargar_entorno() {
  if [[ "$MODO" == "docker" ]]; then
    [[ -f "$ARCHIVO_ENTORNO" ]] || { echo "Falta $ARCHIVO_ENTORNO (ejecuta el script desde la carpeta de Predia)." >&2; exit 1; }
    # Solo se leen las variables de la base de datos; el resto del archivo no se interpreta como código.
    DB_USER="$(grep -E '^DB_USER=' "$ARCHIVO_ENTORNO" | head -1 | cut -d= -f2-)"; DB_USER="${DB_USER:-predia}"
    DB_NAME="$(grep -E '^DB_NAME=' "$ARCHIVO_ENTORNO" | head -1 | cut -d= -f2-)"; DB_NAME="${DB_NAME:-predia}"
  else
    DB_USER="${PGUSER:?Define PGUSER}"
    DB_NAME="${PGDATABASE:?Define PGDATABASE}"
  fi
}

compose() { docker compose --env-file "$ARCHIVO_ENTORNO" -f "$COMPOSE_ARCHIVO" "$@"; }

# pg_dump en el modo elegido, escribiendo en la salida estándar.
volcar() {
  if [[ "$MODO" == "docker" ]]; then
    compose exec -T db pg_dump -U "$DB_USER" -Fc --no-owner "$DB_NAME"
  else
    pg_dump -Fc --no-owner "$DB_NAME"
  fi
}

# pg_restore --list leyendo el archivo por la entrada estándar: comprueba que el respaldo se puede leer completo.
listar() {
  if [[ "$MODO" == "docker" ]]; then
    compose exec -T db pg_restore --list > /dev/null
  else
    pg_restore --list > /dev/null
  fi
}

# Restaura el archivo (entrada estándar) en la base indicada, reemplazando lo que tenga.
restaurar_en() {
  local base="$1"
  if [[ "$MODO" == "docker" ]]; then
    compose exec -T db pg_restore -U "$DB_USER" -d "$base" --clean --if-exists --no-owner --exit-on-error
  else
    pg_restore -d "$base" --clean --if-exists --no-owner --exit-on-error
  fi
}

sql() {
  local base="$1" consulta="$2"
  if [[ "$MODO" == "docker" ]]; then
    compose exec -T db psql -U "$DB_USER" -d "$base" -v ON_ERROR_STOP=1 -tAc "$consulta"
  else
    psql -d "$base" -v ON_ERROR_STOP=1 -tAc "$consulta"
  fi
}
