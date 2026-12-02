# Predia en casa: instalarlo en el computador de Helen, sin gastar

> **Qué está probado y qué no.** Los archivos de esta versión se validaron (el `docker-compose.casa.yml` se lee bien, la regla de seguridad que acepta `http://` solo en la red local tiene pruebas). **Pero las imágenes de Docker nunca se han construido, ni Predia se ha levantado así**: no había Docker donde se escribió. La primera vez en el computador de tus padres es la prueba real. Hazla **con tiempo, antes** de dejarlo en manos de Helen, y si algo falla, pásame el mensaje exacto.

## ¿Mismo repositorio, nuevo repositorio o nueva carpeta?

**El mismo repositorio, sin copiarlo ni bifurcarlo.** Predia es un solo programa. Lo que hace «de Helen» a una instalación no está en el código, está en tres sitios que **no se suben a GitHub**:

| Qué | Dónde vive | Se sube a GitHub |
|---|---|---|
| El programa | La carpeta `predia` (el repositorio clonado) | Sí, es el mismo para todos |
| Las claves y la configuración | El archivo `.env.casa` dentro de esa carpeta | **No** (está en `.gitignore`) |
| Sus datos y su marca (nombre, color, logo, ícono) | La base de datos, en un volumen de Docker | **No** |

Cada inmobiliaria que instales después es **otra instalación del mismo programa**: la misma carpeta clonada en otro computador (o servidor), con su `.env` y su base. Para actualizar a todos, un `git pull` y listo. Así aprendes un solo proceso y lo repites.

## Lo que necesitas

- **El computador de tus padres**: Windows 10/11 de 64 bits o Mac, **8 GB de memoria** (con 4 GB funciona muy justo) y 20 GB libres. Tiene que quedar **prendido** cuando trabajen.
- **Docker Desktop** y **Git** (gratis; Docker Desktop es gratis para negocios pequeños). En Windows, Git trae **Git Bash**, que es donde se escriben los comandos de esta guía.
- **Internet** para la instalación y para el correo.
- Una cuenta de **Gmail** (la de Helen) con la verificación en dos pasos.
- Acceso al **router** (para fijarle una dirección fija al computador).

## 1. Preparar el computador (45 minutos)

1. Instala **Docker Desktop** (docker.com). En Windows te pedirá activar WSL 2 y reiniciar. Ábrelo y en **Settings → General** marca *Start Docker Desktop when you sign in*.
2. En Docker Desktop → **Settings → Resources**, deja **al menos 4 GB** de memoria.
3. Instala **Git** (git-scm.com). En Windows, déjalo con las opciones por defecto.
4. **Que no se duerma:** en la configuración de energía, que no suspenda cuando está enchufado. Si se duerme, Predia deja de responder.
5. **Dirección fija en la red.** Averigua la IP del computador (Windows: `ipconfig`; Mac: Ajustes → Red) y en el router reserva esa IP para este equipo («DHCP reservado» o «IP estática»). Sin esto, un día cambia y los demás ya no entran. Anótala; en esta guía es `192.168.1.20`.

## 2. Bajar Predia

En Git Bash (Windows) o la Terminal (Mac):

```bash
git clone https://github.com/sebastianace/PREDIA.git predia
cd predia
```

Pedirá tu usuario de GitHub (el repositorio es privado): hazlo **tú, con tu sesión**, no dejes tus credenciales en el computador de ellos. Mientras el PR #28 no esté fusionado a `main`, usa la rama del trabajo:
`git clone -b feature/endurecimiento-seguridad-jv81xv https://github.com/sebastianace/PREDIA.git predia`.

## 3. Configurar (`.env.casa`)

```bash
cp .env.casa.example .env.casa
```

Ábrelo con el Bloc de notas / un editor y llena:

| Variable | Qué poner |
|---|---|
| `PREDIA_URL_CASA` | `http://192.168.1.20` (la IP fija del paso 5) |
| `DB_PASSWORD` | Una aleatoria: `openssl rand -base64 24` en Git Bash |
| `JWT_SECRET` | Otra aleatoria: `openssl rand -base64 48` |
| `PREDIA_ADMIN_EMAIL` / `PREDIA_ADMIN_NOMBRE` | El correo y nombre de Helen |
| `PREDIA_INMOBILIARIA_NOMBRE` | `Helen Rodríguez` (el NIT puede ir vacío) |
| `MAIL_USUARIO` y `PREDIA_CORREO_REMITENTE` | La cuenta de Gmail de Helen, en las dos |
| `MAIL_CLAVE` | La **contraseña de aplicación** de Gmail (abajo), no su contraseña normal |
| `OPENAI_API_KEY` | **Déjala vacía**: Predia funciona en modo manual y no cuesta nada |

**Contraseña de aplicación de Gmail:** en la cuenta de Google → *Seguridad* → activa la **verificación en dos pasos** → busca **«Contraseñas de aplicaciones»** → crea una llamada «Predia» → copia las 16 letras (sin espacios) en `MAIL_CLAVE`. Es gratis y permite unos 500 correos al día; Google puede cambiar estas reglas, así que se confirma con el **correo de prueba** (paso 5).

## 4. Levantar Predia

```bash
docker compose --env-file .env.casa -f docker-compose.casa.yml up -d --build
```

La **primera vez tarda 10 a 25 minutos** (descarga y compila todo). Cuando termine:

```bash
docker compose --env-file .env.casa -f docker-compose.casa.yml ps          # los 3 servicios en «running»
curl http://localhost/api/sistema/salud                                      # {"estado":"ok"}
```

Si `app` se reinicia sin parar, mira por qué: `docker compose --env-file .env.casa -f docker-compose.casa.yml logs app`. Si dice que **«Predia no arranca en producción con esta configuración»**, el mensaje nombra qué falta (casi siempre una clave demasiado corta).

Si el puerto 80 ya lo usa otro programa, pon `PUERTO_WEB=8088` en `.env.casa`, añade `:8088` a `PREDIA_URL_CASA` y vuelve a levantar.

## 5. Primer ingreso y correo de prueba

1. El enlace para que Helen cree su contraseña sale **una sola vez** en el log:
   ```bash
   docker compose --env-file .env.casa -f docker-compose.casa.yml logs app | grep "crear su contraseña"
   ```
   Ábrelo en el navegador del computador, crea la contraseña y entra. Guarda el enlace si no alcanzas: vale 72 horas.
2. **Usuarios → Enviar un correo de prueba**: debe llegar al Gmail de Helen. Si no llega, revisa `MAIL_USUARIO`, `MAIL_CLAVE` (sin espacios) y que el remitente sea la misma cuenta.
3. Sigue `docs/DIA_DE_INSTALACION.md` desde la sección 4 (marca, ajustes y datos reales). En la sección de celulares, usa `http://192.168.1.20`.

## 6. Entrar desde los demás

Desde cualquier celular o computador **conectado al mismo Wi-Fi**, abre `http://192.168.1.20`. Invita a tu papá y a tu hermano desde **Usuarios**; a ti puedes darte un usuario de asesor para ayudar con las publicaciones. En esta casa los 4 serán administrador o asesores de la misma inmobiliaria.

> **Qué NO pasa:** fuera del Wi-Fi de la casa nadie entra. Es el precio de no pagar nada. Para visitas con el celular hace falta el servidor (`docs/COMPRAR_SERVIDOR.md`), y pasar a él es sencillo: se hace un respaldo aquí y se restaura allá con `./scripts/restaurar.sh`, sin perder nada.

## 7. Respaldos: lo único que no puedes saltarte

Los datos viven **solo** en ese computador. Si se daña, se pierden. Cada viernes, y antes de cualquier actualización:

```bash
COPIA_EXTERNA="/d/predia" ./casa/respaldar.sh      # Windows: /d/ es la USB D:
COPIA_EXTERNA="/Volumes/USB/predia" ./casa/respaldar.sh      # Mac
```

Apunta `COPIA_EXTERNA` a una **USB** o a la carpeta de **Google Drive/OneDrive** del computador (los respaldos tienen datos personales de clientes: en Drive, que sea la cuenta de Helen, no compartida). **Una vez**, contigo presente, comprueba que se puede restaurar: `ARCHIVO_ENTORNO=.env.casa COMPOSE_ARCHIVO=docker-compose.casa.yml ./scripts/verificar-respaldo.sh` (ver `docs/DESPLIEGUE.md`, sección 5).

## 8. Día a día

| Quiero… | Comando (desde la carpeta `predia`) |
|---|---|
| Ver si está vivo | `docker compose --env-file .env.casa -f docker-compose.casa.yml ps` |
| Apagarlo | `docker compose --env-file .env.casa -f docker-compose.casa.yml stop` |
| Encenderlo | `docker compose --env-file .env.casa -f docker-compose.casa.yml start` |
| Actualizarlo | Respaldo primero; luego `git pull` y `docker compose --env-file .env.casa -f docker-compose.casa.yml up -d --build` |

Al reiniciar el computador, Predia se levanta solo cuando Docker Desktop arranca (al iniciar sesión).

## Seguridad en casa
- **No abras puertos en el router** hacia el computador (nada de «port forwarding»): sin HTTPS no debe verse desde internet.
- El Wi-Fi con **contraseña fuerte** (WPA2/WPA3) y sin compartirlo con vecinos. Dentro de la casa el tráfico va sin cifrar; es aceptable ahí, no en un Wi-Fi público.
- Una **contraseña por persona** (nadie comparte la de Helen) y el computador con su propia contraseña de Windows.
- Si se pierde o roban el computador, los datos están dentro: usa el cifrado del disco (BitLocker en Windows Pro, FileVault en Mac).

## Cuando crezcas
Esta instalación es para empezar y aprender. Cuando tus padres la usen a diario y quieran entrar desde la calle, o cuando llegue la primera inmobiliaria grande, se pasa a un servidor con dominio y HTTPS (`docs/COMPRAR_SERVIDOR.md` y `docs/DESPLIEGUE.md`): mismo programa, mismos datos (respaldo y restauración), otro `.env`.
