import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/cliente'
import type { EstadoInmueble as Estado, ExtrasInventario, Inmueble, ResumenDiario } from '../api/tipos'
import { FotoDeInmueble } from '../componentes/FotoInmueble'
import { Terreno } from '../componentes/Terreno'
import { MapaNodos, type Nodo } from '../componentes/MapaNodos'
import { Icono, type NombreIcono } from '../componentes/Iconos'
import { formatoFecha, formatoPesos } from '../formato'
import { useSesion } from '../sesion/Sesion'

const ordenEstados: Estado[] = ['DISPONIBLE', 'SEPARADO', 'ARRENDADO', 'VENDIDO']

const saludo = () => {
  const hora = new Date().getHours()
  return hora < 12 ? 'Buenos días' : hora < 19 ? 'Buenas tardes' : 'Buenas noches'
}

const atajosAdmin: { a: string; titulo: string; detalle: string; icono: NombreIcono }[] = [
  { a: '/equipo', titulo: 'Equipo', detalle: 'Rendimiento', icono: 'barras' },
  { a: '/usuarios', titulo: 'Usuarios', detalle: 'Invitar y activar', icono: 'clientes' },
  { a: '/marca', titulo: 'Marca', detalle: 'Logo y color', icono: 'chispa' },
  { a: '/ajustes', titulo: 'Ajustes', detalle: 'Cómo trabaja el equipo', icono: 'escudo' },
]

const fecha = new Intl.DateTimeFormat('es-CO', { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date())
const hoy = fecha.charAt(0).toUpperCase() + fecha.slice(1)


export function Inicio() {
  const { usuario } = useSesion()
  const [inmuebles, setInmuebles] = useState<Inmueble[] | null>(null)
  const [resumen, setResumen] = useState<ResumenDiario | null>(null)
  const [anunciosPorCorregir, setAnunciosPorCorregir] = useState(0)

  useEffect(() => {
    api<ExtrasInventario>('/inventario/extras').then((e) => setAnunciosPorCorregir(e.resumen.paraRetirar + e.resumen.precioViejo)).catch(() => setAnunciosPorCorregir(0))
    api<Inmueble[]>('/inmuebles').then(setInmuebles).catch(() => setInmuebles([]))
    api<ResumenDiario>('/resumen-diario').then(setResumen).catch(() => setResumen(null))
  }, [])

  const ordenados = [...(inmuebles ?? [])].sort(
    (a, b) => ordenEstados.indexOf(a.estado) - ordenEstados.indexOf(b.estado))
  const disponibles = ordenados.filter((i) => i.estado === 'DISPONIBLE')
  const conteo = (e: Estado) => ordenados.filter((i) => i.estado === e).length
  const esAdmin = usuario?.rol === 'ADMIN'
  const cifra = (listo: boolean, n: number) => (listo ? n : '—')
  const conVencidos = resumen?.bloqueados.some((b) => b.vencidos > 0) ?? false

  const nodosInventario: Nodo[] = [
    { etiqueta: 'Disponibles', valor: cifra(!!inmuebles, conteo('DISPONIBLE')), tono: 'cian', a: '/inventario', descripcion: `${conteo('DISPONIBLE')} inmuebles disponibles` },
    { etiqueta: 'Separados', valor: cifra(!!inmuebles, conteo('SEPARADO')), tono: 'cobalto', a: '/inventario', descripcion: `${conteo('SEPARADO')} inmuebles separados` },
    { etiqueta: 'Arrendados', valor: cifra(!!inmuebles, conteo('ARRENDADO')), tono: 'violeta', a: '/inventario', descripcion: `${conteo('ARRENDADO')} inmuebles arrendados` },
    { etiqueta: 'Vendidos', valor: cifra(!!inmuebles, conteo('VENDIDO')), tono: 'cobalto', a: '/inventario', descripcion: `${conteo('VENDIDO')} inmuebles vendidos` },
  ]
  const sinCerrar = resumen?.bloqueados.length ?? 0
  const porAprobar = resumen?.recordatoriosPorAprobar ?? 0
  const mensajes = resumen?.solicitudesPorAtender ?? 0
  const vencen = resumen?.vencenEstaSemana.length ?? 0
  const nodosNegocios: Nodo[] = [
    { etiqueta: 'Sin cerrar', valor: cifra(!!resumen, sinCerrar), tono: conVencidos ? 'peligro' : sinCerrar > 0 ? 'alerta' : 'cobalto', a: '/negocios', descripcion: `${sinCerrar} negocios sin cerrar` },
    { etiqueta: 'Por aprobar', valor: cifra(!!resumen, porAprobar), tono: porAprobar > 0 ? 'alerta' : 'violeta', a: '/recordatorios', descripcion: `${porAprobar} recordatorios por aprobar` },
    { etiqueta: 'Mensajes', valor: cifra(!!resumen, mensajes), tono: 'violeta', a: '/solicitudes', descripcion: `${mensajes} mensajes de compradores por atender` },
    { etiqueta: 'Vencen esta semana', valor: cifra(!!resumen, vencen), tono: vencen > 0 ? 'alerta' : 'cian', a: '/firmas', descripcion: `${vencen} documentos vencen esta semana` },
  ]

  return (
    <div className="mx-auto max-w-4xl">
      <header className="relative isolate overflow-hidden rounded-[18px] bg-gradient-to-br from-prusia to-prusia-claro px-5 pb-5 pt-6 text-white md:px-8 md:pb-4 md:pt-7">
        <div className="rejilla absolute inset-0 -z-20 opacity-60 [mask-image:radial-gradient(70%_90%_at_50%_40%,#000,transparent)]" aria-hidden="true" />
        <div className="absolute inset-0 -z-10 bg-[radial-gradient(60%_70%_at_10%_0%,color-mix(in_srgb,var(--color-cobalto)_35%,transparent),transparent_60%),radial-gradient(50%_60%_at_100%_100%,color-mix(in_srgb,var(--color-violeta)_38%,transparent),transparent_60%)]" aria-hidden="true" />
        <p className="rotulo flex items-center gap-3 text-[11px] text-cian"><span className="h-px w-7 bg-current" aria-hidden="true" />{hoy}</p>
        <h1 className="ancha mt-2 text-[30px] font-semibold leading-[1.06] text-white md:text-[38px]">
          {saludo()}, <span className="texto-degradado">{usuario?.nombre.split(' ')[0]}</span>
        </h1>
        <p className="mt-1 text-[#b9c6e0]">{esAdmin ? 'Esto es lo que pasa hoy en toda la inmobiliaria.' : 'Esto es lo que pide tu atención hoy.'}</p>

        <MapaNodos izquierda={nodosInventario} derecha={nodosNegocios} className="-mx-2 mt-2 hidden md:block"
          etiqueta={esAdmin ? 'Mapa del día de la inmobiliaria' : 'Mapa de tu día'} />

        <ul className="mt-5 grid grid-cols-2 gap-2.5 md:hidden">
          {[...nodosInventario.slice(0, 1), ...nodosNegocios.slice(0, 3)].map((n) => (
            <li key={n.etiqueta}>
              <Link to={n.a ?? '/'} className="block rounded-[14px] border border-white/10 bg-white/[0.07] px-3.5 py-3">
                <span className="rotulo block text-[10px] text-[#9aa7c0]">{n.etiqueta}</span>
                <span className="ancha cifra block text-2xl font-bold text-white">{n.valor}</span>
              </Link>
            </li>
          ))}
        </ul>
      </header>

      {esAdmin && (
        <nav aria-label="Atajos de administración" className="mt-4 grid grid-cols-2 gap-2.5 lg:grid-cols-4">
          {atajosAdmin.map((x) => (
            <Link key={x.a} to={x.a} className="flex items-center gap-3 rounded-[14px] border border-linea bg-white px-3.5 py-3 transition-colors hover:border-cobalto">
              <span className="degradado-boton grid size-9 shrink-0 place-items-center rounded-[10px] text-white" aria-hidden="true"><Icono nombre={x.icono} className="size-4" /></span>
              <span className="min-w-0">
                <span className="block truncate text-sm font-semibold text-tinta">{x.titulo}</span>
                <span className="block truncate text-xs text-niebla">{x.detalle}</span>
              </span>
            </Link>
          ))}
        </nav>
      )}

      {anunciosPorCorregir > 0 && (
        <Link to="/inventario" className="mt-4 flex flex-wrap items-center justify-between gap-2 rounded-[12px] border border-[#f0c5cb] border-l-[3px] border-l-sello bg-white px-4 py-3 text-sm hover:bg-papel/50">
          <span className="text-tinta"><b className="text-sello">{anunciosPorCorregir === 1 ? '1 anuncio por corregir.' : `${anunciosPorCorregir} anuncios por corregir.`}</b> Hay inmuebles vendidos que siguen publicados o anuncios con el precio viejo.</span>
          <span className="font-semibold text-cobalto">Ver el inventario</span>
        </Link>
      )}

      <div className="mt-8 grid grid-cols-1 gap-8 xl:grid-cols-[minmax(0,1.1fr)_minmax(0,1fr)]">
        <section aria-labelledby="titulo-ofrecer">
          <div className="flex items-baseline justify-between gap-4">
            <h2 id="titulo-ofrecer" className="ancha text-xl font-semibold">Para ofrecer</h2>
            <Link to="/inventario" className="text-sm font-medium text-cobalto hover:text-cobalto-hondo">Ver inventario</Link>
          </div>
          <p className="mt-0.5 text-sm text-niebla">Del más económico al más costoso.</p>
          <ul className="mt-4 divide-y divide-linea overflow-hidden rounded-panel border border-linea bg-white">
            {[...disponibles]
              .sort((a, b) => (a.precioVenta ?? a.canonArriendo ?? 0) - (b.precioVenta ?? b.canonArriendo ?? 0))
              .map((i) => (
                <li key={i.id} className="flex items-center gap-4 px-4 py-3.5">
                  <div className="relative isolate size-14 shrink-0 overflow-hidden rounded-[12px] bg-cobalto-suave">
                    <Terreno semilla={i.id * 31 + 7} ancho={120} alto={120} niveles={6} grosor={2.4}
                      className="absolute inset-0 -z-20 size-full text-cobalto" />
                    <FotoDeInmueble inmuebleId={i.id} foto={i.foto} tam="miniatura" titulo={i.titulo} />
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="truncate font-medium text-tinta">{i.titulo}</div>
                    <div className="truncate text-sm text-niebla">{i.barrio}, {i.ciudad}</div>
                  </div>
                  <div className="ancha cifra shrink-0 text-right font-semibold text-tinta">
                    {formatoPesos(i.operacion === 'VENTA' ? i.precioVenta : i.canonArriendo)}
                    {i.operacion === 'ARRIENDO' && <span className="block text-xs font-normal text-niebla">al mes</span>}
                  </div>
                </li>
              ))}
            {inmuebles && disponibles.length === 0 && (
              <li className="px-4 py-4 text-sm text-niebla">No hay inmuebles disponibles. Revisa el inventario para cambiar su estado.</li>
            )}
          </ul>
        </section>

        <section aria-labelledby="titulo-cierres">
          <div className="flex items-baseline justify-between gap-4">
            <h2 id="titulo-cierres" className="ancha text-xl font-semibold">Cierres de negocio</h2>
            <Link to="/negocios" className="text-sm font-medium text-cobalto hover:text-cobalto-hondo">Ver negocios</Link>
          </div>

          {resumen && resumen.bloqueados.length === 0 && (
            <p className="mt-3 text-sm text-niebla">
              {resumen.negociosAbiertos === 0 ? 'No tienes negocios abiertos.' : 'Todos tus negocios abiertos están listos para firmar.'}
            </p>
          )}
          <ul className="mt-4 divide-y divide-linea overflow-hidden rounded-panel border border-linea bg-white">
            {resumen?.bloqueados.map((b) => (
              <li key={b.negocioId}>
                <Link to={`/negocios/${b.negocioId}`} className="block px-4 py-4 hover:bg-papel/60">
                  <div className="flex items-start justify-between gap-3">
                    <div className="min-w-0">
                      <div className="truncate font-medium text-tinta">{b.inmueble}</div>
                      <div className="truncate text-sm text-niebla">Vende {b.propietario}{b.fechaFirma && ` · firma ${formatoFecha(b.fechaFirma)}`}</div>
                    </div>
                    {b.vencidos > 0
                      ? <span className="flex shrink-0 items-center gap-1.5 rounded-full bg-red-50 px-2.5 py-1 text-xs font-semibold text-sello"><span className="size-1.5 rounded-full bg-sello" aria-hidden="true" />{b.vencidos} vencido{b.vencidos === 1 ? '' : 's'}</span>
                      : <span className="flex shrink-0 items-center gap-1.5 rounded-full bg-ambar-suave px-2.5 py-1 text-xs font-semibold text-ambar"><span className="size-1.5 rounded-full bg-ambar" aria-hidden="true" />{b.semaforo}</span>}
                  </div>
                  <p className="mt-2 text-sm text-grafito">{b.pendientes.join(' · ')}</p>
                </Link>
              </li>
            ))}
          </ul>

          {resumen && resumen.vencenEstaSemana.length > 0 && (
            <div className="mt-6">
              <h3 className="text-sm font-semibold text-tinta">Vencen esta semana</h3>
              <ul className="mt-2 divide-y divide-linea overflow-hidden rounded-panel border border-linea bg-white text-sm">
                {resumen.vencenEstaSemana.map((v) => (
                  <li key={`${v.negocioId}-${v.documento}`} className="flex items-center justify-between gap-3 px-4 py-3">
                    <span className="min-w-0 truncate text-grafito">{v.documento} · {v.inmueble}</span>
                    <span className="shrink-0 text-ambar">{v.diasRestantes === 0 ? 'vence hoy' : `en ${v.diasRestantes} día${v.diasRestantes === 1 ? '' : 's'}`}</span>
                  </li>
                ))}
              </ul>
            </div>
          )}

          {resumen && resumen.solicitudesPorAtender > 0 && (
            <Link to="/solicitudes" className="mt-4 flex items-center justify-between gap-3 rounded-[12px] border border-cobalto/20 bg-cobalto-suave px-4 py-3 text-sm text-prusia">
              <span><strong>{resumen.solicitudesPorAtender}</strong> mensaje{resumen.solicitudesPorAtender === 1 ? '' : 's'} de compradores por atender</span>
              <span className="font-medium">Ver</span>
            </Link>
          )}

          {resumen && resumen.recordatoriosPorAprobar > 0 && (
            <Link to="/recordatorios" className="mt-4 flex items-center justify-between gap-3 rounded-[12px] border border-cobalto/20 bg-cobalto-suave px-4 py-3 text-sm text-prusia">
              <span><strong>{resumen.recordatoriosPorAprobar}</strong> recordatorio{resumen.recordatoriosPorAprobar === 1 ? '' : 's'} por aprobar</span>
              <span className="font-medium">Revisar</span>
            </Link>
          )}
        </section>
      </div>
    </div>
  )
}
