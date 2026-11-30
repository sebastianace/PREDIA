# Lista de lanzamiento: de tu computador a tus primeros clientes

Lo que ya está hecho en el código y **lo que solo puedes hacer tú**, en el orden recomendado.

## A. Antes de poner a tus padres con datos reales

| # | Qué | Quién | Cómo |
|---|---|---|---|
| 1 | Correr **toda la suite de pruebas** en tu Mac con Docker (`./mvnw test`). Varias pruebas de integración se escribieron pero no se pudieron ejecutar donde se desarrollaron. | Tú | Si alguna falla, pásame el mensaje. |
| 2 | **Sin gastar:** instalar Predia en el computador de tus padres, solo para el Wi-Fi de la casa: `docs/INSTALACION_EN_CASA.md`. O, para entrar desde la calle, contratar un **servidor** (Ubuntu 24.04, 4 GB de RAM) y un **dominio**. | Tú | `docs/DESPLIEGUE.md`, secciones 1 y 2; qué comprar y cuánto cuesta: `docs/COMPRAR_SERVIDOR.md`. |
| 3 | Abrir una cuenta de **correo transaccional** (Brevo, Resend o SES) y verificar tu dominio. | Tú | Sin esto las invitaciones y recordatorios no llegan. |
| 4 | Decidir la **IA**: OpenAI (rápido, sin hardware, los textos salen a OpenAI) o modo manual. | Tú | Pon la clave en `.env.production`. |
| 5 | **Levantar Predia** en el servidor. | Tú (con la guía) | `docs/DESPLIEGUE.md`, secciones 3 y 4. La primera construcción de las imágenes Docker es la prueba real. |
| 6 | Probar **Usuarios → Enviar un correo de prueba**. | Tú | Debe llegarte. |
| 7 | **Respaldos**: programar el de cada noche, sacar una copia fuera del servidor y **probar una restauración**. | Tú | `docs/DESPLIEGUE.md`, sección 5. |
| 8 | **Monitoreo**: UptimeRobot sobre `/api/sistema/salud`. | Tú | Sección 6. |
| 9 | Configurar la **marca** de tus padres (menú **Marca**; los datos y el logo están en `docs/marcas/helen-rodriguez/`) y cargar sus **datos reales**: inventario (con **Importar desde Excel**), dueños, tasas de crédito vigentes (**Tasas**) y los parámetros de la inmobiliaria. Borrar cualquier dato de ejemplo. | Tú y tus padres | `docs/GUIA_ASESOR.md`. El paso a paso del día en su casa: `docs/DIA_DE_INSTALACION.md`. |

## B. La semana de prueba con tus padres

Usen Predia **en su trabajo real** durante una semana, sin explicaciones extra. Anota cada vez que se atasquen, pregunten «¿y cómo hago…?» o no usen algo: eso vale más que cualquier función nueva. Revisa si **Seguimiento** les está recordando a los clientes correctos y si los mensajes de WhatsApp les sirven tal cual o los reescriben (eso dice qué ajustar en la redacción).

## C. Antes de cobrarle a otra inmobiliaria

| # | Qué | Quién |
|---|---|---|
| 1 | **Abogado**: revisar los borradores de `docs/legal/` y responder las preguntas de `docs/legal/LEEME.md` (sociedad, RNBD, transmisión internacional a OpenAI, límites de responsabilidad). | Tú + abogado |
| 2 | Decidir **cuánto cobras y cómo**. Para empezar basta una mensualidad por transferencia; una pasarela de pagos (por ejemplo Wompi) solo cuando tengas varios clientes. | Tú |
| 3 | Definir el **soporte**: por dónde te escriben (WhatsApp), en qué horario y qué respondes. | Tú |
| 4 | Dar de alta al cliente: `./scripts/alta-inmobiliaria.sh` y enviarle el enlace. Que cargue su inventario con **Importar desde Excel**. | Tú |
| 5 | Mostrarle `docs/GUIA_ASESOR.md` a su equipo y acompañar la primera semana. | Tú |

## D. Lo que todavía no existe (decídelo con el primer cliente grande)

- ~~Marca propia por inmobiliaria~~ **Ya existe** (menú **Marca**): nombre, logo, color, letra y datos de contacto por inmobiliaria. El correo lleva el logo y la pestaña/celular el ícono propio (sube el ícono en **Marca → Ícono**).
- **Pasarela de pagos y facturación** dentro de Predia.
- **Publicar en Finca Raíz o Metrocuadrado**, y WhatsApp por API oficial (hoy es por enlace: el asesor toca «Enviar»).
- **App móvil instalable** (PWA) y **firma electrónica** de documentos.
- **Recordarle documentos al comprador** (hoy los recordatorios son para el vendedor).
- ~~Pantalla de parámetros~~ y ~~que cada asesor vea solo sus clientes~~ **ya existen** (menú **Ajustes**: «Cómo trabaja tu equipo» y los parámetros de seguimiento y crédito).

## E. Cada mes

Probar una restauración de respaldo (`verificar-respaldo.sh`), revisar que el monitoreo avisa, actualizar las tasas de crédito y actualizar Predia (`docs/DESPLIEGUE.md`, sección 7, siempre con un respaldo antes).
