# Día de instalación con Helen Rodríguez

Predia **no se instala en el portátil**: corre en un servidor y el portátil (y el celular) solo lo abren con el navegador. Lo que se hace ese día es dejarlo listo para trabajar. Marca cada paso.

> **¿Sin servidor, en el computador de ellos?** Primero haz `docs/INSTALACION_EN_CASA.md` (pasos 1 a 5) y vuelve aquí en la sección 4. La dirección de Predia será `http://192.168.1.20` (la IP fija que reservaste) y solo abre dentro del Wi-Fi de la casa.
>
> Si usas un servidor, antes de este día debe estar hecho lo de `docs/LANZAMIENTO.md`, sección A, puntos 1 a 8: pruebas con Docker, servidor y dominio, correo, IA decidida, Predia levantado, correo de prueba recibido, respaldos y monitoreo.

## 1. Lo que llevas
- [ ] La dirección de Predia (por ejemplo `https://predia.tu-dominio.com`) y que abra desde tu propio celular con datos móviles.
- [ ] El enlace para crear la contraseña del administrador (vale 72 horas; se genera con `docs/DESPLIEGUE.md`, «El primer administrador»). Si caducó, reenvíalo desde **Usuarios**.
- [ ] Los archivos de `docs/marcas/helen-rodriguez/`: `logo-propuesta.png` e `icono-propuesta.png` (si Helen ya tiene un logo propio, ese tiene prioridad).
- [ ] El Excel de inventario de ellos (aunque esté desordenado) y las tasas de crédito vigentes de los bancos.
- [ ] Una hoja de papel para anotar todo lo que se atasque.

## 2. En el portátil
- [ ] Navegador actualizado (Chrome o Edge). Abrir la dirección de Predia y **guardarla como favorito**.
- [ ] Crear el acceso directo en el escritorio: en Chrome, menú ⋮ → *Guardar y compartir* → *Crear acceso directo* (marcar «Abrir como ventana»). Se verá con el ícono de Helen una vez subido.
- [ ] Iniciar WhatsApp Web (o WhatsApp de escritorio) en el mismo portátil: los mensajes de seguimiento abren WhatsApp con el texto listo, y Helen solo toca **Enviar**.
- [ ] Probar la impresora: se imprimirá la hoja de reducción de crédito (paso 6).
- [ ] No guardar la contraseña en un papel pegado al portátil: usar el gestor de contraseñas del navegador o uno que ellos ya conozcan.

## 3. Primer ingreso
- [ ] Helen abre el enlace, **crea su contraseña** (mínimo 10 caracteres) y entra.
- [ ] Anotar la contraseña de forma segura **y quién puede recuperarla** (se reenvía desde Usuarios).
- [ ] Invitar al otro asesor (el papá de Sebastián) desde **Usuarios**: le llega un correo con su enlace. Sirve además para comprobar que el correo funciona de verdad.

## 4. Marca de Helen (menú **Marca**)
- [ ] Nombre «Helen Rodríguez», subtítulo «Asesora Inmobiliaria», color `#237FC0`, WhatsApp 311 877 7719, Instagram `@helenjohanna07`, TikTok `helenrodriguez617`, correo `helenjohanna07@gmail.com`. Sitio web **vacío**.
- [ ] Subir el **logo** y el **ícono**. Recargar la página: la pestaña debe mostrar el ícono y los colores deben ser los de Helen.
- [ ] Revisar la letra elegida (clásica) y que todo se lea bien en el celular.

## 5. Ajustes (menú **Ajustes**)
- [ ] «Cómo trabaja tu equipo»: tus padres trabajan juntos, así que **dejar apagado** «cada asesor ve solo sus clientes».
- [ ] Revisar días sin contacto, % de cuota máxima e inicial, y el **correo remitente** (debe ser de un dominio verificado).
- [ ] **Tasas**: cargar las vigentes y quitar las de ejemplo.

## 6. Datos reales y primera prueba
- [ ] **Inventario → Importar desde Excel**: bajar la plantilla, pasar sus inmuebles y subirla. Corregir lo que marque; no guarda nada hasta que todo esté bien.
- [ ] Registrar el dueño de cada inmueble y sus anuncios (Facebook, TikTok, Instagram) en la ficha.
- [ ] Crear un cliente real y mirar **Seguimiento**: ¿aparece el cliente correcto con un mensaje que Helen firmaría?
- [ ] Abrir el mensaje por WhatsApp y comprobar que el texto llega listo para enviar.
- [ ] Una **simulación de reducción de crédito** y **imprimirla**: revisar el logo, el contacto al pie y que no diga nada de Predia.
- [ ] Un recordatorio por correo a un vendedor de prueba (con el correo del propio Sebastián): debe llegar con el logo arriba y la firma. **Míralo en el celular, en Gmail**.
- [ ] Borrar los datos de ejemplo y de prueba.

## 7. En los celulares de Helen y su esposo
- [ ] Abrir la dirección y entrar. Chrome (Android) → ⋮ → *Agregar a la pantalla de inicio*; Safari (iPhone) → Compartir → *Añadir a pantalla de inicio*. Es un acceso directo, no una app: necesita internet.
- [ ] Comprobar que el menú, el seguimiento y las fotos se ven y se tocan bien en pantalla pequeña.

## 8. Antes de irte
- [ ] Hacer un **respaldo manual** (`./scripts/respaldo.sh`) con los datos ya cargados y comprobar que el de la noche está programado.
- [ ] Confirmar que el monitoreo (UptimeRobot) tiene tu correo o WhatsApp.
- [ ] Explicar en 5 minutos lo único que importa: **Seguimiento** cada mañana, **Inventario** al publicar y al bajar un precio, y **Negocios** para ver qué falta para firmar. El resto lo descubren con `docs/GUIA_ASESOR.md`.
- [ ] Dejarles tu WhatsApp para dudas y decirles que la primera semana **anoten lo que no entiendan**: eso decide qué mejorar.
- [ ] Recordarles que las escrituras y minutas las siguen haciendo con su plan de Claude, fuera de Predia.

## Si algo no sale
- **No abre la página:** `curl https://TU-DOMINIO/api/sistema/salud` desde otro lugar; si no responde, `docker compose -f docker-compose.prod.yml ps` en el servidor.
- **No llega el correo:** revisar `MAIL_*` y el remitente (`docs/DESPLIEGUE.md`, «Comprobar»).
- **El ingreso no muestra la marca de Helen:** con una sola inmobiliaria se muestra sola; con varias hace falta la **dirección propia** en la marca.
- **El enlace de contraseña caducó:** reenviarlo desde **Usuarios**.
