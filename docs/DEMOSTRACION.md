# Mostrar Predia a otra inmobiliaria (demostración sin marca)

Ya existe una inmobiliaria de demostración: **«Altos Inmobiliaria»** (Bucaramanga), con inmuebles, clientes, un negocio y asesores ficticios (los datos y las tasas son de ejemplo). **No tiene marca configurada**, así que se ve Predia puro: su azul de plano, su letra y su nombre.

## Dónde correrla
**En tu propio computador, nunca en la instalación de Helen.** Así lo de tus padres y lo que enseñas no se mezclan y no gastas nada:

1. `./arrancar.sh` (levanta Docker, el backend y el frontend; ver `README.md`).
2. Abre `http://localhost:5173`.

La demostración trae datos solo si `DEMO_HABILITADA` está activa (lo está por defecto en tu computador). En el servidor de producción está **apagada** a propósito (`docker-compose.prod.yml`).

## Con quién entrar
| Usuario | Rol | Para mostrar |
|---|---|---|
| `admin@altos.test` | Administrador | Marca, Ajustes, Usuarios, Equipo |
| `laura@altos.test` | Asesora | El trabajo diario: Seguimiento, Inventario, Clientes, Negocios |
| `andres@altos.test`, `camila@altos.test` | Asesores | Equipo y rendimiento |

Contraseña: la de `DEMO_PASSWORD` en tu `.env` (en `.env.example` es `Predia2026!`).

## Un recorrido de 10 minutos
1. **Seguimiento** (Laura): los clientes que hay que llamar hoy y el mensaje de WhatsApp ya redactado. Se toca **Enviar**: Predia nunca manda nada solo.
2. **Inventario**: un inmueble con su dueño, sus fotos y dónde está anunciado (Facebook, TikTok, Instagram).
3. **Negocios**: el semáforo de qué le falta al vendedor para firmar y los recordatorios que se aprueban antes de salir.
4. **Reducción de crédito**: simular y **imprimir** la hoja.
5. **Importar desde Excel**: «tus inmuebles entran en un minuto».
6. Como administrador, **Marca**: poner **su** nombre, su color y su logo y ver cómo toda la aplicación, la hoja impresa y los correos cambian en el momento. Es lo que más impresiona.

## Después de mostrar la marca de ellos
No hay botón para «quitar» la marca. Para volver a Predia puro, **reinicia la base de la demostración**:

```bash
docker compose down -v      # borra los datos de DEMOSTRACIÓN de tu computador (no los de producción)
./arrancar.sh               # vuelve a sembrar «Altos»
```

## Si quieres enseñarla en una dirección pública
Solo cuando ya tengas servidor y dominio (`docs/COMPRAR_SERVIDOR.md`): un segundo despliegue aparte, por ejemplo `demo.tu-dominio.co`, con su propia base de datos y `DEMO_HABILITADA=true`. **Nunca** la misma instalación que usa Helen: la demostración trae usuarios con contraseña conocida.
