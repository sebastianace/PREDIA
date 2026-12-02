# Qué comprar para poner Predia en línea (y cuánto cuesta)

Esta guía te dice **qué comprar, en qué orden y qué elegir en cada pantalla**. Después de comprar, sigue `docs/DESPLIEGUE.md` para instalar.

> **Sobre los precios.** Son aproximados y **cambian seguido** (Hetzner, por ejemplo, subió precios y renombró planes en 2026). Compruébalos en la página de pago antes de comprar. Todos los valores de abajo son una referencia para que sepas si lo que te cobran es razonable, no una cotización.

## Lo que vas a comprar

| # | Qué | Para qué | Costo de referencia |
|---|---|---|---|
| 1 | **Servidor (VPS)** | Donde corre Predia | ~5 a 20 USD al mes |
| 2 | **Dominio** | La dirección (`helen.tu-dominio.co`) | ~15 a 30 USD al año (renovación) |
| 3 | **Cuenta de correo** | Invitaciones y recordatorios | 0 USD para empezar |
| 4 | **Clave de OpenAI** (opcional) | La IA | Pago por uso; sin clave Predia funciona en modo manual |

Para empezar con Helen cuentas con unos **10 a 25 USD al mes** más el dominio. Cobrarle a otras inmobiliarias deja de ser un tema de costos de servidor mucho antes de que lleguen al segundo cliente.

## 1. El servidor

**Lo mínimo que necesita Predia:** Ubuntu 24.04, 2 CPU, **4 GB de RAM** y 40 GB de disco (la base de datos, el backend y el OCR de PDF escaneados lo piden). Con 2 GB se queda sin memoria.

**Opciones para empezar** (cualquiera sirve; elige una):
- **Hetzner Cloud**: la más barata por lo que da (plan de 4 GB de RAM, entre 5 y 10 USD al mes según el plan vigente; hay planes «CX» baratos y «CPX» más caros). Sus sedes están en Europa y en EE. UU. (Ashburn/Hillsboro): elige **Ashburn (EE. UU. este)**, la más cercana a Colombia.
- **DigitalOcean o Vultr**: algo más caras (unos 20 a 24 USD al mes por 4 GB), interfaz más sencilla, y con sedes en EE. UU. y São Paulo. Buena opción si prefieres pagar con tarjeta internacional sin complicaciones.

**Qué elegir al crear el servidor:**
- Sistema: **Ubuntu 24.04**.
- Región: la más cercana a Colombia (Ashburn o Miami; São Paulo sirve).
- **Una clave SSH** en lugar de contraseña (el proveedor te guía; es más seguro y evita ataques por contraseña).
- **Copias automáticas del proveedor (backups)**: actívalas (unos 20 % más) **además** de los respaldos de Predia: son la segunda red de seguridad.
- IPv4 pública incluida (algunos proveedores la cobran aparte, ~0,5 USD).

**Pago:** el proveedor pide tarjeta de crédito o débito internacional (Visa/Mastercard con compras en dólares habilitadas). Pídele al banco que active las compras internacionales antes.

**Un detalle legal para anotar:** el servidor queda fuera de Colombia, y eso cuenta como transferencia internacional de datos personales (Ley 1581). No te frena para empezar con tus padres, pero **hay que decírselo al abogado** (ya está en su lista: `docs/legal/LEEME.md`). Si más adelante quieres un servidor en Colombia, existen proveedores locales, pero cuestan más y la guía de instalación es la misma.

## 2. El dominio

- Compra un **`.com`**, **`.co`** o **`.com.co`**. El `.com.co` suele ser el más barato de renovar (≈15 a 18 USD al año); el `.co` aparece a 1 USD el primer año en algunos registradores, pero **renueva mucho más caro** (≈30 USD): mira siempre el precio de renovación, no el del primer año.
- Dónde: GoDaddy (con pesos colombianos), Namecheap, OVH o Dynadot; cualquiera sirve.
- Un nombre que puedas conservar con los años (el tuyo o el de Predia, no el de una inmobiliaria concreta): cada cliente cuelga de él, por ejemplo `helen.predia.co` y `demo.predia.co`.
- **No compres paquetes de hosting ni «constructor de páginas»**: solo el dominio.
- Activa la **renovación automática** y la verificación en dos pasos de la cuenta del registrador: perder el dominio es perder el acceso a Predia.

**Después de comprar, un solo ajuste:** en el DNS del dominio crea un registro **A** para `predia` (o el nombre que elijas) que apunte a la **IP del servidor**. Tarda desde minutos hasta unas horas.

## 3. El correo (para que lleguen invitaciones y recordatorios)

- **Brevo**, **Resend** o **Amazon SES**. Para empezar, Brevo: plan gratis de **300 correos al día**, sobra para Helen. Revisa en sus condiciones si el plan gratis añade una marca propia al pie («Enviado con Brevo»): si la pone, no se vería profesional y conviene el plan pago más barato.
- Crea la cuenta, **verifica tu dominio** (te dará 2 o 3 registros DNS: SPF, DKIM y a veces DMARC; los pegas en el DNS del dominio) y copia **host, puerto, usuario y clave SMTP**.
- Sin esa verificación los correos caen en spam.
- Con eso llenas `MAIL_HOST`, `MAIL_PORT`, `MAIL_USUARIO` y `MAIL_CLAVE` y el remitente (`PREDIA_CORREO_REMITENTE`, de tu dominio, por ejemplo `no-responder@tu-dominio.co`).

## 4. La IA (decídelo, no es urgente)

- **Sin clave:** Predia funciona en modo manual (la búsqueda es por texto y los recordatorios salen de una plantilla). Es una buena forma de empezar y no cuesta nada.
- **Con OpenAI:** crea una cuenta en la plataforma de OpenAI, **pon un límite de gasto mensual bajo** (por ejemplo 10 USD) y copia la clave. Los textos que se mandan a la IA salen hacia OpenAI: ya está en la política de datos de `docs/legal/`.
- **Nunca pegues la clave en un chat ni la subas al repositorio**: va solo en `.env.production` del servidor.

## Orden recomendado (un fin de semana)

1. [ ] Activar compras internacionales en tu tarjeta.
2. [ ] Comprar el **dominio** (sección 2).
3. [ ] Crear el **servidor** (sección 1) y anotar su IP.
4. [ ] Crear el registro **A** en el DNS apuntando a esa IP.
5. [ ] Abrir la cuenta de **correo** y verificar el dominio (sección 3).
6. [ ] Seguir `docs/DESPLIEGUE.md`: preparar el servidor, configurar `.env.production`, levantar, crear el primer administrador.
7. [ ] **Usuarios → Enviar un correo de prueba**: debe llegarte.
8. [ ] Programar los respaldos y el monitoreo (`DESPLIEGUE.md`, secciones 5 y 6).
9. [ ] Pasar al día de instalación: `docs/DIA_DE_INSTALACION.md`.

## Cuidado con
- **Guardar las claves** (proveedor, registrador, correo, servidor) en un gestor de contraseñas, y quién más puede recuperarlas. Si tú no estás, tus padres no deben quedarse sin acceso.
- **Pagos que fallan:** si la tarjeta vence, el proveedor apaga el servidor. Pon una alerta de calendario unos días antes del vencimiento.
- **La primera construcción** de las imágenes Docker en el servidor tarda varios minutos y es la prueba real: si falla, pásame el mensaje de error.
