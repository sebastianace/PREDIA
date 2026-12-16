import { useCallback, useEffect, useState } from 'react'
import { api, ErrorApi } from '../api/cliente'
import type { CanalContacto, EstadoSeguimiento, FuenteCliente, SeguimientoCliente as Seguimiento } from '../api/tipos'
import { Aviso, Campo, Segmentado, claseBotonPrimario, claseBotonSecundario, claseInput } from './Formulario'
import { CANALES, ESTADOS, FUENTES, textoCanal, textoMotivo } from './seguimiento'
import { formatoFecha, formatoFechaHora } from '../formato'

/** Hoy como «AAAA-MM-DD» en la hora del navegador (el campo de fecha no acepta una anterior). */
function hoyISO(): string {
  const d = new Date()
  const dos = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${dos(d.getMonth() + 1)}-${dos(d.getDate())}`
}

/**
 * El seguimiento de un cliente en su ficha: de dónde llegó, en qué punto va, el próximo contacto y el historial.
 * Todo lo escribe el asesor; Predia solo calcula cuándo toca volver a escribirle.
 */
export function SeguimientoCliente({ clienteId }: { clienteId: number }) {
  const [s, setS] = useState<Seguimiento | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [trabajando, setTrabajando] = useState(false)

  const [canal, setCanal] = useState<CanalContacto>('WHATSAPP')
  const [nota, setNota] = useState('')
  const [proximo, setProximo] = useState('')
  const [descartando, setDescartando] = useState(false)
  const [motivo, setMotivo] = useState('')

  const cargar = useCallback(() => {
    api<Seguimiento>(`/clientes/${clienteId}/seguimiento`).then(setS).catch((e) => setError(e.message))
  }, [clienteId])
  useEffect(() => { cargar() }, [cargar])

  const guardar = async (llamada: () => Promise<Seguimiento>) => {
    setTrabajando(true)
    setError(null)
    try {
      setS(await llamada())
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo guardar. Intenta de nuevo.')
    } finally {
      setTrabajando(false)
    }
  }

  const cambiarEstado = (estado: EstadoSeguimiento) => {
    if (estado === 'DESCARTADO') { setDescartando(true); return }
    setDescartando(false)
    guardar(() => api<Seguimiento>(`/clientes/${clienteId}/seguimiento`, { method: 'PUT', body: JSON.stringify({ estado }) }))
  }
  const descartar = () => guardar(async () => {
    const r = await api<Seguimiento>(`/clientes/${clienteId}/seguimiento`, {
      method: 'PUT', body: JSON.stringify({ estado: 'DESCARTADO', motivoDescarte: motivo.trim() }),
    })
    setDescartando(false)
    setMotivo('')
    return r
  })
  const cambiarFuente = (fuente: FuenteCliente) =>
    guardar(() => api<Seguimiento>(`/clientes/${clienteId}/seguimiento`, { method: 'PUT', body: JSON.stringify({ fuente }) }))

  const registrar = () => guardar(async () => {
    const r = await api<Seguimiento>(`/clientes/${clienteId}/contactos`, {
      method: 'POST',
      body: JSON.stringify({ canal, nota: nota.trim(), proximoContacto: proximo === '' ? null : proximo }),
    })
    setNota('')
    setProximo('')
    return r
  })

  if (!s) return <p className="text-sm text-niebla">{error ?? 'Cargando seguimiento…'}</p>
  const cerrado = s.estado === 'COMPRADO' || s.estado === 'DESCARTADO'

  return (
    <div className="grid gap-4 lg:grid-cols-[minmax(0,1.3fr)_minmax(0,1fr)]">
      <div className="min-w-0 space-y-4 rounded-panel border border-linea bg-white p-4 md:p-5">
        <div role="group" aria-label="En qué punto va el cliente" className="flex flex-wrap gap-1.5">
          {ESTADOS.map((e) => (
            <button key={e.valor} type="button" disabled={trabajando} aria-pressed={s.estado === e.valor} onClick={() => cambiarEstado(e.valor)}
              className={`rounded-control border px-3 py-1.5 text-sm font-medium transition-colors ${
                s.estado === e.valor ? 'border-cobalto bg-cobalto text-white' : 'border-linea bg-papel text-grafito hover:border-niebla'}`}>
              {e.texto}
            </button>
          ))}
        </div>

        {descartando && (
          <div className="space-y-2 rounded-control border border-linea bg-papel/60 p-3">
            <Campo etiqueta="¿Por qué se descarta?" ayuda="Por ejemplo: compró en otro lado, ya no busca, no contesta.">
              {(id) => <input id={id} value={motivo} maxLength={200} onChange={(e) => setMotivo(e.target.value)} className={claseInput} />}
            </Campo>
            <div className="flex gap-2">
              <button type="button" disabled={trabajando || motivo.trim() === ''} onClick={descartar} className={claseBotonPrimario}>Descartar al cliente</button>
              <button type="button" onClick={() => setDescartando(false)} className={claseBotonSecundario}>Cancelar</button>
            </div>
          </div>
        )}
        {s.estado === 'DESCARTADO' && s.motivoDescarte && <p className="text-sm text-grafito">Motivo del descarte: {s.motivoDescarte}</p>}

        <dl className="grid gap-3 text-sm sm:grid-cols-[minmax(11.5rem,1.6fr)_minmax(0,1fr)_minmax(0,1.2fr)]">
          <div>
            <dt className="rotulo text-niebla">Llegó por</dt>
            <dd>
              <select aria-label="Origen del cliente" value={s.fuente} disabled={trabajando}
                onChange={(e) => cambiarFuente(e.target.value as FuenteCliente)} className={`${claseInput} mt-1 py-1.5 text-sm`}>
                {FUENTES.map((f) => <option key={f.valor} value={f.valor}>{f.texto}</option>)}
              </select>
            </dd>
          </div>
          <div>
            <dt className="rotulo text-niebla">Último contacto</dt>
            <dd className="mt-1.5 font-medium text-tinta">{s.ultimoContacto ? formatoFecha(s.ultimoContacto) : 'Aún no se le ha escrito'}</dd>
          </div>
          <div>
            <dt className="rotulo text-niebla">Próximo contacto</dt>
            <dd className={`mt-1.5 font-medium ${s.pendienteHoy ? 'text-sello' : 'text-tinta'}`}>
              {cerrado ? '—' : s.pendienteHoy ? textoMotivo(s.pendienteHoy.motivo, s.pendienteHoy.diasSinContacto) : formatoFecha(s.proximoContacto)}
            </dd>
          </div>
        </dl>

        <div>
          <h3 className="text-sm font-semibold text-tinta">Historial</h3>
          {s.contactos.length === 0 ? (
            <p className="mt-1 text-sm text-niebla">Todavía no hay contactos registrados. El primero que registres aparecerá aquí.</p>
          ) : (
            <ol className="mt-2 space-y-3">
              {s.contactos.map((c) => (
                <li key={c.id} className="relative border-l-2 border-linea pb-1 pl-4">
                  <span className="absolute -left-[7px] top-1 size-3 rounded-full border-2 border-cobalto bg-white" aria-hidden="true" />
                  <div className="text-xs text-niebla">{formatoFechaHora(c.creadoEn)} · {textoCanal(c.canal)} · {c.asesor}</div>
                  {c.nota && <p className="text-sm text-tinta">{c.nota}</p>}
                  {c.inmueblesOfrecidos.length > 0 && (
                    <p className="text-xs text-grafito">Se le ofreció: {c.inmueblesOfrecidos.map((i) => i.titulo).join(', ')}</p>
                  )}
                </li>
              ))}
            </ol>
          )}
        </div>
      </div>

      <div className="min-w-0 space-y-3 rounded-panel border border-linea bg-white p-4 md:p-5">
        <h3 className="text-sm font-semibold text-tinta">Registrar un contacto</h3>
        <Segmentado etiqueta="Cómo hablaron" valor={canal} opciones={CANALES} onChange={setCanal} />
        <Campo etiqueta="Qué dijo el cliente" ayuda="Opcional. Sirve para retomar la conversación con el mensaje correcto.">
          {(id) => <textarea id={id} value={nota} rows={3} maxLength={1000} onChange={(e) => setNota(e.target.value)} className={claseInput} />}
        </Campo>
        <Campo etiqueta="Volver a escribirle el" ayuda="Opcional. Si lo dejas vacío, Velocity IA Estate cuenta los días desde este contacto.">
          {(id) => <input id={id} type="date" min={hoyISO()} value={proximo} onChange={(e) => setProximo(e.target.value)} className={claseInput} />}
        </Campo>
        <button type="button" disabled={trabajando} onClick={registrar} className={claseBotonPrimario}>Guardar contacto</button>
        <p className="text-xs text-niebla">Escribirle por primera vez a un cliente nuevo lo pasa a «Conversando».</p>
        {error && <Aviso tipo="error">{error}</Aviso>}
      </div>
    </div>
  )
}
