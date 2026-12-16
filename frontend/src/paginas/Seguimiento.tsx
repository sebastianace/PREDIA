import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, ErrorApi } from '../api/cliente'
import type { Bandeja, BorradorMensaje, EstadoSeguimiento, FuenteCliente, ItemBandeja } from '../api/tipos'
import { Avatar } from '../componentes/Avatar'
import { Aviso, MarcaIa, claseBotonSecundario, claseInput } from '../componentes/Formulario'
import { Icono } from '../componentes/Iconos'
import { PanelAzul } from '../componentes/PanelAzul'
import { ESTADOS, FUENTES, esUrgente, textoEstado, textoFuente, textoMotivo } from '../componentes/seguimiento'
import { formatoFecha, formatoPesos } from '../formato'
import { useSesion } from '../sesion/Sesion'

const claseWhatsapp =
  'inline-flex items-center gap-2 whitespace-nowrap rounded-control bg-emerald-700 px-4 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-emerald-800'

/** El borrador de un cliente: texto editable, inmuebles que encajan y los botones del asesor. Predia no envía nada. */
function PanelBorrador({ item, onListo, onCerrar }: { item: ItemBandeja; onListo: () => void; onCerrar: () => void }) {
  const [borrador, setBorrador] = useState<BorradorMensaje | null>(null)
  const [texto, setTexto] = useState('')
  const [nota, setNota] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [trabajando, setTrabajando] = useState(false)
  const [copiado, setCopiado] = useState(false)

  useEffect(() => {
    let vigente = true
    api<BorradorMensaje>(`/seguimiento/clientes/${item.clienteId}/borrador`, { method: 'POST' })
      .then((b) => { if (vigente) { setBorrador(b); setTexto(b.texto) } })
      .catch((e) => { if (vigente) setError(e.message) })
    return () => { vigente = false }
  }, [item.clienteId])

  const enlace = borrador?.numeroWhatsapp ? `https://wa.me/${borrador.numeroWhatsapp}?text=${encodeURIComponent(texto)}` : null

  const copiar = async () => {
    try {
      await navigator.clipboard.writeText(texto)
      setCopiado(true)
      window.setTimeout(() => setCopiado(false), 2500)
    } catch {
      setError('No se pudo copiar. Selecciona el texto y cópialo a mano.')
    }
  }

  const accion = async (llamada: () => Promise<unknown>) => {
    setTrabajando(true)
    setError(null)
    try {
      await llamada()
      onListo()
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo guardar. Intenta de nuevo.')
      setTrabajando(false)
    }
  }

  const yaLeEscribi = () => accion(() => api(`/clientes/${item.clienteId}/contactos`, {
    method: 'POST',
    body: JSON.stringify({
      canal: 'WHATSAPP', nota: nota.trim(), inmueblesOfrecidos: borrador?.inmuebles.map((s) => s.inmueble.id) ?? [],
    }),
  }))
  const posponer = (dias: number) => accion(() => api(`/seguimiento/clientes/${item.clienteId}/posponer`, {
    method: 'POST', body: JSON.stringify({ dias }),
  }))

  if (!borrador) {
    return (
      <div className="border-t border-dashed border-linea px-4 py-4 md:px-5" aria-live="polite">
        {error ? <Aviso tipo="error">{error}</Aviso> : <p className="text-sm text-niebla">Preparando el mensaje…</p>}
      </div>
    )
  }

  const idTexto = `mensaje-${item.clienteId}`
  const idNota = `nota-${item.clienteId}`
  return (
    <div className="grid gap-5 border-t border-dashed border-linea px-4 py-4 md:px-5 lg:grid-cols-[minmax(0,1.15fr)_minmax(0,1fr)]">
      <div className="min-w-0 space-y-3">
        <div className="flex flex-wrap items-center gap-2">
          <label htmlFor={idTexto} className="text-sm font-medium text-tinta">Mensaje para {item.nombre.split(' ')[0]}</label>
          {borrador.origen === 'IA' ? <MarcaIa /> : <span className="rounded-full bg-papel px-2 py-px text-[11px] text-grafito">Mensaje base de Velocity IA Estate</span>}
        </div>
        <textarea id={idTexto} value={texto} onChange={(e) => setTexto(e.target.value)} rows={12} className={`${claseInput} leading-relaxed`} />
        <div className="flex flex-wrap items-center gap-2">
          {enlace ? (
            <a href={enlace} target="_blank" rel="noopener noreferrer" className={claseWhatsapp}>
              <Icono nombre="enviar" className="size-4" />Enviar por WhatsApp
            </a>
          ) : null}
          <button type="button" onClick={copiar} className={claseBotonSecundario}>{copiado ? 'Texto copiado' : 'Copiar texto'}</button>
        </div>
        {!enlace && (
          <p className="text-sm text-ambar">
            Este cliente no tiene un celular válido guardado: copia el texto y pégalo en tu chat, o <Link className="font-medium underline" to={`/clientes/${item.clienteId}/editar`}>agrega su celular</Link>.
          </p>
        )}
        <p className="text-xs text-niebla">
          «Enviar por WhatsApp» abre el chat con este texto ya escrito. Tú tocas «Enviar» desde tu número. Revisa el texto antes: Velocity IA Estate no envía nada por su cuenta.
        </p>

        <div className="space-y-1.5 border-t border-linea pt-3">
          <label htmlFor={idNota} className="text-sm font-medium text-tinta">Qué dijo el cliente <span className="font-normal text-niebla">(opcional)</span></label>
          <input id={idNota} value={nota} maxLength={1000} onChange={(e) => setNota(e.target.value)} className={claseInput}
            placeholder="Por ejemplo: quiere algo más grande" />
          <div className="flex flex-wrap items-center gap-2 pt-1">
            <button type="button" disabled={trabajando} onClick={yaLeEscribi}
              className="whitespace-nowrap rounded-control bg-tinta px-4 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-prusia disabled:cursor-not-allowed disabled:bg-niebla">
              Ya le escribí
            </button>
            <button type="button" disabled={trabajando} onClick={() => posponer(3)} className={claseBotonSecundario}>Posponer 3 días</button>
            <button type="button" disabled={trabajando} onClick={() => posponer(7)} className={claseBotonSecundario}>7 días</button>
            <button type="button" onClick={onCerrar} className="px-2 py-2 text-sm text-niebla hover:text-tinta">Cerrar</button>
          </div>
        </div>
        {error && <Aviso tipo="error">{error}</Aviso>}
      </div>

      <div className="min-w-0 space-y-2">
        <div className="rotulo text-[11px] text-niebla">Por qué estos inmuebles (reglas, no IA)</div>
        {borrador.inmuebles.length === 0 && borrador.aviso && <Aviso tipo="info">{borrador.aviso}</Aviso>}
        <ul className="space-y-2">
          {borrador.inmuebles.map(({ inmueble: i, razones }) => (
            <li key={i.id} className="rounded-control border border-linea bg-papel/50 px-3 py-2.5">
              <div className="flex items-start justify-between gap-3">
                <Link to={`/inventario/${i.id}/editar`} className="min-w-0 truncate text-sm font-semibold text-tinta hover:text-cobalto">{i.titulo}</Link>
                <span className="cifra shrink-0 text-sm font-semibold text-prusia">{formatoPesos(i.precioVenta ?? i.canonArriendo)}</span>
              </div>
              <div className="text-xs text-niebla">{i.barrio} · {i.habitaciones} hab. · {i.areaM2} m²</div>
              <ul className="mt-1.5 space-y-0.5 text-xs text-emerald-800">
                {razones.map((r) => <li key={r} className="flex items-start gap-1.5"><Icono nombre="circuloCheck" className="mt-px size-3.5 shrink-0" />{r}</li>)}
              </ul>
            </li>
          ))}
        </ul>
        {borrador.inmuebles.length > 0 && (
          <p className="text-xs text-niebla">Al marcar «Ya le escribí», Velocity IA Estate anota que se los ofreciste y no se los repite en el próximo mensaje.</p>
        )}
      </div>
    </div>
  )
}

function Tarjeta({ item, abierto, onAbrir, onCerrar, onListo }: {
  item: ItemBandeja; abierto: boolean; onAbrir: () => void; onCerrar: () => void; onListo: () => void
}) {
  const compra = item.intencion === 'COMPRAR'
  const urgente = esUrgente(item.motivo)
  return (
    <li className={`overflow-hidden rounded-panel border bg-white ${abierto ? 'border-cobalto shadow-[0_0_0_3px_var(--color-cobalto-suave)]' : 'border-linea'}`}>
      <div className="flex flex-wrap items-center gap-x-4 gap-y-3 px-4 py-3.5 md:px-5">
        <div className="flex min-w-0 flex-[1_1_16rem] items-center gap-3.5">
          <Avatar nombre={item.nombre} tamano="enorme" tono="suave" foto={{ ruta: `/clientes/${item.clienteId}/foto`, version: item.fotoVersion }} />
          <div className="min-w-0">
            <Link to={`/clientes/${item.clienteId}`} className="ancha block truncate text-base font-semibold text-tinta hover:text-cobalto">{item.nombre}</Link>
            <div className="truncate text-sm text-niebla">
              {compra ? 'Quiere comprar' : 'Quiere arrendar'}
              {item.tope != null && ` · ${compra ? 'hasta' : 'canon hasta'} ${formatoPesos(item.tope)}`}
              {item.zonas.length > 0 && ` · ${item.zonas.join(', ')}`}
            </div>
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-1.5">
          <span className="rounded-full border border-linea bg-papel px-2.5 py-0.5 text-xs font-medium text-grafito">{textoFuente(item.fuente)}</span>
          <span className="rounded-full border border-linea bg-papel px-2.5 py-0.5 text-xs font-medium text-grafito">{textoEstado(item.estado)}</span>
        </div>
        <span className={`text-sm font-semibold ${urgente ? 'text-sello' : 'text-ambar'}`}>{textoMotivo(item.motivo, item.diasSinContacto)}</span>
        <button type="button" onClick={abierto ? onCerrar : onAbrir} aria-expanded={abierto}
          className="ml-auto whitespace-nowrap rounded-control bg-cobalto px-4 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-cobalto-hondo">
          {abierto ? 'Ocultar mensaje' : 'Preparar mensaje'}
        </button>
      </div>
      {abierto && <PanelBorrador item={item} onListo={onListo} onCerrar={onCerrar} />}
    </li>
  )
}

export function Seguimiento() {
  const [bandeja, setBandeja] = useState<Bandeja | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [fuente, setFuente] = useState<FuenteCliente | 'TODAS'>('TODAS')
  const [abierto, setAbierto] = useState<number | null>(null)
  const { usuario } = useSesion()
  const [asesorFiltro, setAsesorFiltro] = useState<'TODOS' | 'SIN' | number>('TODOS')

  const cargar = useCallback(() => {
    api<Bandeja>('/seguimiento/hoy').then((b) => { setBandeja(b); setError(null) }).catch((e) => setError(e.message))
  }, [])
  useEffect(() => { cargar() }, [cargar])

  const fuentesPresentes = useMemo(
    () => FUENTES.filter((f) => bandeja?.pendientes.some((p) => p.fuente === f.valor)), [bandeja])
  const visibles = useMemo(
    () => (bandeja?.pendientes ?? []).filter((p) => (fuente === 'TODAS' || p.fuente === fuente)
      && (asesorFiltro === 'TODOS' || (asesorFiltro === 'SIN' ? p.asesorId == null : p.asesorId === asesorFiltro))), [bandeja, fuente, asesorFiltro])
  const asesoresPendientes = useMemo(() => {
    const m = new Map<number, string>()
    ;(bandeja?.pendientes ?? []).forEach((p) => { if (p.asesorId != null && p.asesorNombre) m.set(p.asesorId, p.asesorNombre) })
    return [...m.entries()].map(([id, nombre]) => ({ id, nombre }))
  }, [bandeja])
  const haySinAsesor = (bandeja?.pendientes ?? []).some((p) => p.asesorId == null)
  const cuantosDe = (a: 'TODOS' | 'SIN' | number) => (bandeja?.pendientes ?? []).filter((p) => a === 'TODOS' || (a === 'SIN' ? p.asesorId == null : p.asesorId === a)).length

  const listo = () => { setAbierto(null); cargar() }
  const total = bandeja?.pendientes.length ?? 0

  return (
    <div className="mx-auto max-w-4xl">
      <PanelAzul semilla={314} ancho={1000} alto={200} niveles={10} className="rounded-panel px-5 py-5 md:px-6">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div>
            <h1 className="ancha text-[28px] font-semibold leading-tight md:text-4xl">A quién escribir hoy</h1>
            <p className="mt-1 text-sm text-trazo">
              {bandeja ? `${formatoFecha(bandeja.fecha)} · ${total === 0 ? 'Nadie espera un mensaje' : total === 1 ? 'Un cliente espera un mensaje' : `${total} clientes esperan un mensaje`}` : 'Cargando…'}
            </p>
          </div>
          {bandeja && total > 0 && (
            <dl className="flex flex-wrap gap-2">
              {ESTADOS.filter((e) => bandeja.resumen[e.valor]).map((e) => (
                <div key={e.valor} className="min-w-[5.5rem] rounded-control border border-white/25 bg-white/10 px-3 py-1.5">
                  <dd className="ancha cifra text-xl font-semibold leading-tight">{bandeja.resumen[e.valor as EstadoSeguimiento]}</dd>
                  <dt className="text-xs text-trazo">{e.texto}</dt>
                </div>
              ))}
            </dl>
          )}
        </div>
      </PanelAzul>

      {error && <div className="mt-5"><Aviso tipo="error">{error}</Aviso></div>}

      {usuario?.rol === 'ADMIN' && bandeja && total > 0 && (asesoresPendientes.length > 1 || haySinAsesor) && (
        <div role="group" aria-label="Filtrar por asesor" className="mt-5 flex flex-wrap gap-2">
          {[{ v: 'TODOS' as const, t: 'Todos los asesores' }, ...asesoresPendientes.map((a) => ({ v: a.id, t: a.nombre })), ...(haySinAsesor ? [{ v: 'SIN' as const, t: 'Sin asesor' }] : [])].map((o) => (
            <button key={String(o.v)} type="button" aria-pressed={asesorFiltro === o.v} onClick={() => setAsesorFiltro(o.v)}
              className={`rounded-full border px-3.5 py-1.5 text-sm transition-colors ${
                asesorFiltro === o.v ? 'border-tinta bg-tinta text-white' : o.v === 'SIN' ? 'border-ambar bg-white text-ambar' : 'border-linea bg-white text-tinta hover:border-niebla'}`}>
              {o.t} <span className="opacity-60">{cuantosDe(o.v)}</span>
            </button>
          ))}
        </div>
      )}

      {bandeja && total > 0 && fuentesPresentes.length > 1 && (
        <div role="group" aria-label="Filtrar por origen" className="mt-5 flex flex-wrap gap-2">
          {[{ valor: 'TODAS' as const, texto: 'Todos' }, ...fuentesPresentes].map((f) => (
            <button key={f.valor} type="button" aria-pressed={fuente === f.valor} onClick={() => setFuente(f.valor)}
              className={`rounded-full border px-3.5 py-1.5 text-sm transition-colors ${
                fuente === f.valor ? 'border-tinta bg-tinta text-white' : 'border-linea bg-white text-tinta hover:border-niebla'}`}>
              {f.texto}
            </button>
          ))}
        </div>
      )}

      {bandeja && total > 0 && (
        <ul className="mt-5 space-y-3">
          {visibles.map((p) => (
            <Tarjeta key={p.clienteId} item={p} abierto={abierto === p.clienteId}
              onAbrir={() => setAbierto(p.clienteId)} onCerrar={() => setAbierto(null)} onListo={listo} />
          ))}
        </ul>
      )}

      {bandeja && total === 0 && (
        <section className="mt-5 rounded-panel border border-linea bg-white px-5 py-8 text-center" aria-live="polite">
          <h2 className="ancha text-lg font-semibold">Hoy no hay a quién escribir</h2>
          <p className="mx-auto mt-1.5 max-w-md text-sm text-niebla">
            Un cliente aparece aquí cuando lleva {bandeja.diasSinContacto} días sin contacto, cuando una visita ya pasó sin respuesta
            o cuando una oferta lleva 2 días quieta. Si acabas de recibir un contacto nuevo, regístralo para que Velocity IA Estate le haga seguimiento.
          </p>
          <Link to="/clientes/nuevo" className="mt-4 inline-block whitespace-nowrap rounded-control bg-tinta px-4 py-2.5 text-sm font-semibold text-white hover:bg-prusia">Registrar un cliente</Link>
        </section>
      )}
    </div>
  )
}
