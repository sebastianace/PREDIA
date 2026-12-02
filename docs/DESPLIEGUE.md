# Poner Predia en un servidor (producción)

Esta guía lleva a Predia de tu computador a un servidor en internet, con HTTPS, respaldos y monitoreo. Todo corre en tres contenedores: la base de datos (PostgreSQL con pgvector), el backend y un proxy (Caddy) que pone el certificado HTTPS y sirve la interfaz. **Solo el proxy está abierto a internet**; la base de datos y el backend quedan dentro de la red interna de Docker.

> **Qué está probado y qué no.** El `docker-compose.prod.yml` se validó (`docker compose config`: solo el proxy publica puertos y faltar una variable obligatoria da un error claro), y los scripts de respaldo se probaron contra un PostgreSQL 16 real (respaldo, comprobación de integridad, rotación y restauración). **Las imágenes Docker no se pudieron construir donde se escribió esta guía** (no había Docker): la primera construcción en tu servidor es la prueba real. Si algo falla, el mensaje de error dice dónde; los problemas más probables están en la sección «Si algo falla».

## 1. Qué necesitas

| Cosa | Para qué | Notas |
|---|---|---|
| **Un servidor (VPS)** con Ubuntu 24.04 | Donde corre todo | Mínimo 2 vCPU y **4 GB de RAM** (la base de datos, el backend y el OCR de los PDF escaneados lo piden). 40 GB de disco. Con IA local (Ollama) necesitarías mucho más: usa OpenAI. |
| **Un dominio** (p. ej. `predia.tu-dominio.com`) | La dirección y el certificado HTTPS | Crea un registro **A** que apunte a la IP del servidor. |
| **Una cuenta de correo transaccional** | Invitaciones y recordatorios | Brevo, Resend o Amazon SES. Verifica tu dominio con ellos (SPF/DKIM) o los correos caerán en spam. |
| **Una clave de OpenAI** (opcional) | La IA de Predia | Sin clave, Predia funciona en modo manual. Los textos que se envían a la IA salen del servidor hacia OpenAI: dilo en la política de datos (ver `docs/legal/`). |

## 2. Preparar el servidor

Conéctate por SSH y ejecuta (como un usuario con `sudo`, no como root):

```bash
# Firewall: solo SSH y web.
sudo ufw allow OpenSSH && sudo ufw allow 80/tcp && sudo ufw allow 443/tcp && sudo ufw allow 443/udp && sudo ufw enable

# Docker (el método oficial).
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER      # cierra la sesión SSH y vuelve a entrar

# El código de Predia.
sudo mkdir -p /opt/predia && sudo chown $USER /opt/predia
git clone <la dirección de tu repositorio> /opt/predia && cd /opt/predia
```

Para que el servidor se actualice solo con parches de seguridad: `sudo apt install unattended-upgrades`.

## 3. Configurar

```bash
cp .env.production.example .env.production
nano .env.production          # completa TODOS los valores; el archivo explica cada uno
chmod 600 .env.production     # solo tú lo lees: tiene contraseñas
```

Lo imprescindible: `PREDIA_DOMINIO`, `DB_PASSWORD` y `JWT_SECRET` (genera ambos con `openssl rand -base64 48`), los datos del **primer administrador** y el **correo**. `.env.production` nunca se sube al repositorio.

## 4. Levantar

```bash
docker compose --env-file .env.production -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.prod.yml ps        # los tres servicios deben decir «running» (el backend tarda ~1 minuto en estar «healthy»)
```

Para no escribir `--env-file` cada vez: `export COMPOSE_FILE=docker-compose.prod.yml COMPOSE_ENV_FILES=.env.production`.

### El primer administrador

Predia crea la inmobiliaria y a ese administrador **sin contraseña** y escribe **una sola vez** en el log el enlace para crearla (vale 72 horas):

```bash
docker compose -f docker-compose.prod.yml logs app | grep "crear su contraseña"
```

Abre el enlace, crea la contraseña y entra. **Copia el enlace antes de que se pierda en el log**: si caduca, se reenvía desde Usuarios (o se vuelve a crear).

### Comprobar

```bash
curl -I https://predia.tu-dominio.com/                  # 200: la página de ingreso, por HTTPS
curl https://predia.tu-dominio.com/api/sistema/salud    # {"estado":"ok"}
curl -I http://predia.tu-dominio.com                    # redirige a https
```

Después, dentro de Predia, ve a **Usuarios → «Enviar un correo de prueba»**: te llega un mensaje a tu dirección. Si no llega, revisa `MAIL_*` y que el remitente (`PREDIA_CORREO_REMITENTE`) sea de un dominio verificado en tu proveedor.

## 5. Respaldos (no lo dejes para después)

Todo lo que Predia guarda (clientes, inmuebles, negocios, fotos, usuarios) está en la base de datos. Los PDF **no** se guardan: se leen y se borran.

```bash
./scripts/respaldo.sh                       # un respaldo ahora, en ./respaldos
crontab -e                                  # y prográmalo cada noche:
# 15 2 * * * cd /opt/predia && ./scripts/respaldo.sh >> /var/log/predia-respaldo.log 2>&1
```

- **Rotación automática:** guarda 14 días de respaldos diarios y 6 meses de los del día 1 de cada mes (`RETENER_DIAS`, `RETENER_MENSUALES`).
- **Saca una copia del servidor.** Un respaldo en el mismo servidor no te salva si el servidor se pierde. Con [rclone](https://rclone.org) (Backblaze B2, Google Drive, S3…): `COPIA_REMOTA=b2:predia-respaldos ./scripts/respaldo.sh`. Los respaldos tienen datos personales: usa un destino privado y, si puedes, cifrado.
- **Avisos si deja de funcionar:** crea un chequeo en [Healthchecks.io](https://healthchecks.io) y pon su enlace en `AVISO_URL`; si una noche no se hace el respaldo, te escriben.
- **Pruébalos una vez al mes:** `./scripts/verificar-respaldo.sh respaldos/predia-AAAAMMDD-HHMMSS.dump` los restaura en una base temporal, cuenta las filas y la borra, sin tocar la real. Un respaldo que nunca se probó no es un respaldo.
- **Restaurar:** `./scripts/restaurar.sh respaldos/predia-….dump` (guarda primero lo que hay, pide que escribas SI y reinicia el backend).

## 6. Monitoreo

- Crea un monitor en [UptimeRobot](https://uptimerobot.com) (gratis) sobre `https://predia.tu-dominio.com/api/sistema/salud` cada 5 minutos: responde 200 si la aplicación y la base de datos están vivas y 503 si no. Así te enteras antes que tus clientes.
- Los registros: `docker compose -f docker-compose.prod.yml logs -f app`.

## 7. Actualizar a una versión nueva

```bash
cd /opt/predia
./scripts/respaldo.sh                        # siempre primero
git pull
docker compose -f docker-compose.prod.yml up -d --build
```

Las migraciones de la base de datos (Flyway) se aplican solas al arrancar. Si algo sale mal, `./scripts/restaurar.sh` con el respaldo de antes de actualizar.

## 8. Dar de alta a una inmobiliaria cliente

```bash
./scripts/alta-inmobiliaria.sh --nombre "Inmobiliaria Los Cobos" --nit 900123456 \
    --admin-nombre "Ana Gómez" --admin-email ana@loscobos.co
```

Crea la inmobiliaria y a su administrador **sin contraseña** y escribe un enlace (72 horas) para que la cree; envíaselo. Cada inmobiliaria ve **solo** sus datos. Después, el administrador configura **su marca** en el menú **Marca** (nombre, logo, color y datos de contacto: se ven en toda la aplicación, en la hoja impresa y en los portales de sus clientes), invita a su equipo desde **Usuarios** y carga su inventario con **Inventario → Importar desde Excel**. Con una sola inmobiliaria instalada, el ingreso ya muestra su marca; con varias, cada una necesita su propia dirección (campo «Dirección propia» de Marca) apuntando al servidor.

## Si algo falla

| Síntoma | Qué mirar |
|---|---|
| Caddy no consigue el certificado | El dominio debe apuntar a la IP del servidor y los puertos 80 y 443 estar abiertos. `docker compose -f docker-compose.prod.yml logs web` |
| El backend se reinicia | `logs app`: casi siempre falta `JWT_SECRET` o es corto (mínimo 32 caracteres), o la base de datos todavía no estaba lista. |
| «No hay ningún administrador» | Faltan `PREDIA_ADMIN_EMAIL`, `PREDIA_ADMIN_NOMBRE` o `PREDIA_INMOBILIARIA_NOMBRE`. |
| El OCR de PDF escaneados falla | La imagen instala Tesseract con el idioma español; si el `docker build` falla en ese paso, la ruta del idioma cambió (el `ls` del Dockerfile lo detecta y muestra el error). |
| Los correos no llegan | Usuarios → «Enviar un correo de prueba». Dominio sin verificar en el proveedor, o `MAIL_STARTTLS`/`MAIL_PORT` incorrectos (587 con STARTTLS es lo habitual). |

## Alternativa sin Docker

Se puede correr el jar directamente (`./mvnw -DskipTests package` y `java -jar target/predia-*.jar`) con las mismas variables de `.env.production.example`, PostgreSQL 16 con la extensión pgvector, Tesseract en español y un proxy delante. Con Spring detrás de un proxy, define `SERVER_FORWARD_HEADERS_STRATEGY=framework`. No es el camino recomendado: el de Docker evita configurar todo esto a mano.
