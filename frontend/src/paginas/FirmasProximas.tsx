import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, ErrorApi } from '../api/cliente'
import type { FirmaProxima, FirmasProximas as Respuesta, GrupoFirma } from '../api/tipos'
import { Aviso, claseBotonSecundario } from '../componentes/Formulario'
import { PanelAzul } from '../componentes/PanelAzul'
import { aFecha } from '../formato'

const GRUPOS: { valor: GrupoFirma; titulo: string }[] = [
  { valor: 'FECHA_VENCIDA', titulo: 'Fecha vencida' },
  { valor: 'ESTA_SEMANA', titulo: 'Esta semana' },
  { valor: 'MAS_ADELANTE', titulo: 'Más adelante' },
  { valor: 'SIN_FECHA', titulo: 'Sin fecha de firma' },
]

const fechaLarga = new Intl.DateTimeFormat('es-CO', { weekday: 'long', day: 'numeric', month: 'long' })
const fechaDelDia = new Intl.DateTimeFormat('es-CO', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })

const primeraMayuscula = (t: string) => t.charAt(0).toUpperCase() + t.slice(1)
const plural = (n: number, uno: string, varios: string) => `${n} ${n === 1 ? uno : varios}`

type Tono = 'rojo' | 'ambar' | 'verde' | 'neutro'
const tonoCuenta: Record<Tono, string> = {
  rojo: 'text-sello', ambar: 'text-ambar', verde: 'text-emerald-700', neutro: 'text-tinta',
}
const tonoChip: Record<Tono, string> = {
  rojo: 'bg-red-50 text-sello', ambar: 'bg-ambar-suave text-ambar', verde: 'bg-emerald-50 text-emerald-800', neutro: 'bg-papel text-grafito',
}

/** El color de la cuenta regresiva: lo que falta y cuánto tiempo queda. Las reglas de fondo son del backend. */
function tonoDe(f: FirmaProxima): Tono {
  if (f.listoParaFirmar) return 'verde'
  if (f.grupo === 'FECHA_VENCIDA' || (f.diasRestantes != null && f.diasRestantes <= 3)) return 'rojo'
  if (f.grupo === 'ESTA_SEMANA' || f.vencidos > 0) return 'ambar'
  return 'neutro'
}

function textoPendiente(nombre: string, estado: string): string {
  const e = estado === 'VENCIDO' ? 'vencido' : estado === 'POR_VENCER' ? 'por vencer' : 'pendiente'
  return `${nombre} · ${e}`
}

function Tarjeta({ f, onError }: { f: FirmaProxima; onError: (m: string) => void }) {
  const navegar = useNavigate()
  const [trabajando, setTrabajando] = useState(false)
  const tono = tonoDe(f)
  const dias = f.diasRestantes
  const critico = !f.listoParaFirmar && (f.grupo === 'FECHA_VENCIDA' || (dias != null && dias <= 3))

  const preparar = async () => {
    setTrabajando(true)
    try {
      await api(`/negocios/${f.negocioId}/recordatorios`, { method: 'POST' })
      navegar('/recordatorios')
    } catch (e) {
      onError(e instanceof ErrorApi ? e.message : 'No se pudo preparar el recordatorio.')
      setTrabajando(false)
    }
  }

  return (
    <li className="rounded-panel border border-linea bg-white px-4 py-4 md:px-5">
      <div className="grid grid-cols-[auto_minmax(0,1fr)] items-center gap-x-4 gap-y-3 md:grid-cols-[auto_minmax(0,1fr)_auto]">
        <div className="flex min-w-[4.25rem] flex-col items-center rounded-control border border-linea bg-papel/60 px-2 py-1.5">
          <span className={`ancha cifra text-[26px] font-semibold leading-none ${tonoCuenta[tono]}`}>{dias == null ? '—' : Math.abs(dias)}</span>
          <span className="mt-0.5 text-[11px] text-niebla">{dias == null ? 'sin fecha' : dias < 0 ? (Math.abs(dias) === 1 ? 'día de atraso' : 'días de atraso') : dias === 1 ? 'día' : 'días'}</span>
        </div>

        <div className="min-w-0 space-y-1.5">
          <div className="flex flex-wrap items-center gap-2">
            <Link to={`/negocios/${f.negocioId}`} className="ancha text-base font-semibold text-tinta hover:text-cobalto">{f.inmueble}</Link>
            <span className={`rounded-full px-2.5 py-0.5 text-xs font-bold ${tonoChip[tono]}`}>
              {f.listoParaFirmar ? 'Listo para firmar' : plural(f.faltan, 'documento por resolver', 'documentos por resolver')}
            </span>
          </div>
          <p className="text-sm text-niebla">
            {f.fechaFirma ? `Firma el ${fechaLarga.format(aFecha(f.fechaFirma))}` : 'Agrega la fecha tentativa para que Velocity IA Estate cuente los días'}
            {f.propietario && ` · Vendedor: ${f.propietario}`}
          </p>
          {f.pendientes.length > 0 && (
            <ul className="flex flex-wrap gap-1.5">
              {f.pendientes.map((p) => (
                <li key={p.nombre} className={`rounded-control border px-2.5 py-0.5 text-xs ${p.estado === 'VENCIDO' ? 'border-sello text-sello' : 'border-linea bg-papel text-grafito'}`}>
                  {textoPendiente(p.nombre, p.estado)}
                </li>
              ))}
            </ul>
          )}
        </div>

        <div className="col-span-2 flex flex-wrap items-center gap-2 md:col-span-1 md:justify-end">
          {f.pendientes.length > 0 && !f.tieneRecordatorioPorAprobar && (
            <button type="button" onClick={preparar} disabled={trabajando}
              className="whitespace-nowrap rounded-control bg-tinta px-4 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-prusia disabled:cursor-not-allowed disabled:bg-niebla">
              {trabajando ? 'Preparando…' : 'Preparar recordatorio'}
            </button>
          )}
          {f.tieneRecordatorioPorAprobar && (
            <Link to="/recordatorios" className="whitespace-nowrap rounded-control bg-cobalto px-4 py-2.5 text-sm font-semibold text-white hover:bg-cobalto-hondo">Ver recordatorio</Link>
          )}
          <Link to={`/negocios/${f.negocioId}`} className={claseBotonSecundario}>{f.grupo === 'SIN_FECHA' ? 'Poner fecha' : 'Ver negocio'}</Link>
        </div>
      </div>

      {critico && (
        <p className="mt-3 text-sm font-semibold text-sello">
          {f.grupo === 'FECHA_VENCIDA'
            ? 'La fecha de firma ya pasó: actualízala o cierra el negocio.'
            : `La firma es ${dias === 0 ? 'hoy' : dias === 1 ? 'mañana' : `en ${dias} días`} y todavía ${f.faltan === 1 ? 'falta 1 documento' : `faltan ${f.faltan} documentos`}.`}
        </p>
      )}
    </li>
  )
}

/** Los negocios abiertos ordenados por la fecha de firma: cuántos días faltan y qué papeles faltan. Todo sale del motor de reglas. */
export function FirmasProximas() {
  const [datos, setDatos] = useState<Respuesta | null>(null)
  const [error, setError] = useState<string | null>(null)
  const cargar = useCallback(() => {
    api<Respuesta>('/firmas-proximas').then((d) => { setDatos(d); setError(null) }).catch((e) => setError(e.message))
  }, [])
  useEffect(() => { cargar() }, [cargar])

  const porGrupo = useMemo(
    () => GRUPOS.map((g) => ({ ...g, firmas: (datos?.firmas ?? []).filter((f) => f.grupo === g.valor) })).filter((g) => g.firmas.length > 0),
    [datos])

  return (
    <div className="mx-auto max-w-4xl">
      <PanelAzul semilla={521} ancho={1000} alto={200} niveles={10} className="rounded-panel px-5 py-5 md:px-6">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div>
            <h1 className="ancha text-[28px] font-semibold leading-tight md:text-4xl">Firmas próximas</h1>
            <p className="mt-1 text-sm text-trazo">
              {datos ? `${primeraMayuscula(fechaDelDia.format(aFecha(datos.fecha)))} · ${plural(datos.negociosAbiertos, 'negocio abierto', 'negocios abiertos')}` : 'Cargando…'}
            </p>
          </div>
          {datos && datos.negociosAbiertos > 0 && (
            <dl className="flex flex-wrap gap-2">
              {[
                { n: datos.requierenAtencion, t: 'Con faltantes y firma cercana' },
                { n: datos.listosParaFirmar, t: 'Listos para firmar' },
                { n: datos.sinFecha, t: 'Sin fecha' },
              ].map((c) => (
                <div key={c.t} className="max-w-[9.5rem] rounded-control border border-white/25 bg-white/10 px-3 py-1.5">
                  <dd className="ancha cifra text-xl font-semibold leading-tight">{c.n}</dd>
                  <dt className="text-xs leading-tight text-trazo">{c.t}</dt>
                </div>
              ))}
            </dl>
          )}
        </div>
      </PanelAzul>

      {error && <div className="mt-5"><Aviso tipo="error">{error}</Aviso></div>}

      {datos && porGrupo.map((g) => (
        <section key={g.valor} className="mt-6" aria-labelledby={`grupo-${g.valor}`}>
          <h2 id={`grupo-${g.valor}`} className="rotulo mb-2.5 text-[11px] font-bold uppercase tracking-wider text-niebla">{g.titulo}</h2>
          <ul className="space-y-3">
            {g.firmas.map((f) => <Tarjeta key={f.negocioId} f={f} onError={setError} />)}
          </ul>
        </section>
      ))}

      {datos && datos.negociosAbiertos === 0 && (
        <section className="mt-5 rounded-panel border border-linea bg-white px-5 py-8 text-center" aria-live="polite">
          <h2 className="ancha text-lg font-semibold">No hay negocios abiertos</h2>
          <p className="mx-auto mt-1.5 max-w-md text-sm text-niebla">
            Cuando abras un negocio con su fecha tentativa de firma, aquí verás cuántos días faltan y qué papeles faltan.
          </p>
          <Link to="/negocios/nuevo" className="mt-4 inline-block whitespace-nowrap rounded-control bg-tinta px-4 py-2.5 text-sm font-semibold text-white hover:bg-prusia">Abrir un negocio</Link>
        </section>
      )}
    </div>
  )
}
