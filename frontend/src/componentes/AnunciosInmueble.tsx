import { useCallback, useEffect, useState } from 'react'
import { api, ErrorApi } from '../api/cliente'
import type { CanalPublicacion, DuenoInmueble, Inmueble, Propietario, Publicacion } from '../api/tipos'
import { Aviso, Campo, claseBotonSecundario, claseInput } from './Formulario'
import { CANALES_PUBLICACION, esEnlaceWeb } from './publicaciones'
import { RetirarAnuncios } from './RetirarAnuncios'
import { formatoFecha, formatoPesos } from '../formato'

const enlaceDe = (telefono: string | null) => (telefono ? telefono : 'Sin celular')

/** Quién es el dueño del inmueble: se elige entre los ya registrados o se registra uno nuevo (con su autorización de datos). */
function SeccionDueno({ inmuebleId }: { inmuebleId: number }) {
  const [duenos, setDuenos] = useState<Propietario[]>([])
  const [actual, setActual] = useState<DuenoInmueble | null>(null)
  const [seleccion, setSeleccion] = useState<number | ''>('')
  const [nuevo, setNuevo] = useState(false)
  const [nombre, setNombre] = useState('')
  const [celular, setCelular] = useState('')
  const [tipoDoc, setTipoDoc] = useState('CC')
  const [numeroDoc, setNumeroDoc] = useState('')
  const [autoriza, setAutoriza] = useState(false)
  const [trabajando, setTrabajando] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const cargar = useCallback(() => {
    api<Propietario[]>('/propietarios').then(setDuenos).catch(() => setDuenos([]))
    api<{ porInmueble: Record<string, { dueno: DuenoInmueble | null }> }>('/inventario/extras')
      .then((e) => {
        const d = e.porInmueble[String(inmuebleId)]?.dueno ?? null
        setActual(d)
        setSeleccion(d?.id ?? '')
      }).catch(() => setActual(null))
  }, [inmuebleId])
  useEffect(() => { cargar() }, [cargar])

  const asignar = async (propietarioId: number | null) => {
    setTrabajando(true); setError(null)
    try {
      await api(`/inmuebles/${inmuebleId}/propietario`, { method: 'PUT', body: JSON.stringify({ propietarioId }) })
      cargar()
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo guardar el dueño.')
    } finally { setTrabajando(false) }
  }

  const registrar = async () => {
    setTrabajando(true); setError(null)
    try {
      const p = await api<Propietario>('/propietarios', {
        method: 'POST',
        body: JSON.stringify({
          tipoPersona: 'NATURAL', nombre: nombre.trim(), tipoDocumento: tipoDoc, numeroDocumento: numeroDoc.trim(),
          telefono: celular.trim() || null, autorizacionDatos: autoriza,
        }),
      })
      await api(`/inmuebles/${inmuebleId}/propietario`, { method: 'PUT', body: JSON.stringify({ propietarioId: p.id }) })
      setNuevo(false); setNombre(''); setCelular(''); setNumeroDoc(''); setAutoriza(false)
      cargar()
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo registrar al dueño.')
    } finally { setTrabajando(false) }
  }

  return (
    <section aria-labelledby="titulo-dueno" className="rounded-panel border border-linea bg-white p-4 md:p-5">
      <h2 id="titulo-dueno" className="text-lg font-semibold">Dueño</h2>
      <p className="mt-0.5 text-sm text-niebla">Solo lo ve el personal de la inmobiliaria: el comprador nunca ve quién es el dueño.</p>

      {!actual && !nuevo && <p className="mt-3 text-sm font-medium text-ambar">Este inmueble no tiene dueño asignado. Asígnalo para saber a quién llamar.</p>}
      {actual && (
        <p className="mt-3 text-sm text-grafito">
          <b className="text-tinta">{actual.nombre}</b> · {enlaceDe(actual.telefono)}
          {actual.numeroWhatsapp && (
            <> · <a href={`https://wa.me/${actual.numeroWhatsapp}`} target="_blank" rel="noopener noreferrer" className="font-medium text-cobalto hover:underline">Escribirle por WhatsApp</a></>
          )}
        </p>
      )}

      {!nuevo && (
        <div className="mt-3 flex flex-wrap items-end gap-3">
          <div className="min-w-[14rem] flex-1">
            <Campo etiqueta={actual ? 'Cambiar de dueño' : 'Elegir un dueño ya registrado'}>
              {(id) => (
                <select id={id} value={seleccion} onChange={(e) => setSeleccion(e.target.value === '' ? '' : Number(e.target.value))} className={claseInput}>
                  <option value="">Sin dueño</option>
                  {duenos.map((d) => <option key={d.id} value={d.id}>{d.nombre}</option>)}
                </select>
              )}
            </Campo>
          </div>
          <button type="button" disabled={trabajando || seleccion === (actual?.id ?? '')} onClick={() => void asignar(seleccion === '' ? null : seleccion)} className={claseBotonSecundario}>Guardar dueño</button>
          <button type="button" onClick={() => setNuevo(true)} className="px-2 py-2.5 text-sm font-medium text-cobalto hover:underline">Registrar un dueño nuevo</button>
        </div>
      )}

      {nuevo && (
        <div className="mt-3 space-y-3 rounded-control border border-linea bg-papel/60 p-3">
          <div className="grid gap-3 sm:grid-cols-2">
            <Campo etiqueta="Nombre completo">{(id) => <input id={id} value={nombre} onChange={(e) => setNombre(e.target.value)} className={claseInput} />}</Campo>
            <Campo etiqueta="Celular">{(id) => <input id={id} value={celular} onChange={(e) => setCelular(e.target.value)} placeholder="310 123 4567" className={claseInput} />}</Campo>
            <Campo etiqueta="Tipo de documento">
              {(id) => (
                <select id={id} value={tipoDoc} onChange={(e) => setTipoDoc(e.target.value)} className={claseInput}>
                  {['CC', 'CE', 'PASAPORTE', 'NIT'].map((t) => <option key={t} value={t}>{t}</option>)}
                </select>
              )}
            </Campo>
            <Campo etiqueta="Número de documento">{(id) => <input id={id} value={numeroDoc} onChange={(e) => setNumeroDoc(e.target.value)} className={claseInput} />}</Campo>
          </div>
          <label className="flex items-start gap-2 text-sm text-grafito">
            <input type="checkbox" checked={autoriza} onChange={(e) => setAutoriza(e.target.checked)} className="mt-0.5 size-4 accent-[var(--color-cobalto)]" />
            El dueño autorizó el tratamiento de sus datos personales (Ley 1581 de 2012).
          </label>
          <div className="flex gap-2">
            <button type="button" disabled={trabajando || !autoriza || nombre.trim() === '' || numeroDoc.trim() === ''} onClick={() => void registrar()}
              className="whitespace-nowrap rounded-control bg-tinta px-4 py-2.5 text-sm font-semibold text-white hover:bg-prusia disabled:cursor-not-allowed disabled:bg-niebla">Registrar y asignar</button>
            <button type="button" onClick={() => setNuevo(false)} className={claseBotonSecundario}>Cancelar</button>
          </div>
        </div>
      )}
      {error && <div className="mt-3"><Aviso tipo="error">{error}</Aviso></div>}
    </section>
  )
}

/** Dónde está anunciado el inmueble: un interruptor por canal, con su enlace y el precio que dice el anuncio. */
function SeccionCanales({ inmueble, alCambiar }: { inmueble: Inmueble; alCambiar: () => void }) {
  const [anuncios, setAnuncios] = useState<Publicacion[]>([])
  const [enlaces, setEnlaces] = useState<Record<string, string>>({})
  const [error, setError] = useState<string | null>(null)
  const [trabajando, setTrabajando] = useState<string | null>(null)
  const precioActual = inmueble.operacion === 'VENTA' ? inmueble.precioVenta : inmueble.canonArriendo

  const cargar = useCallback(() => {
    api<Publicacion[]>(`/inmuebles/${inmueble.id}/publicaciones`).then((p) => {
      setAnuncios(p)
      setEnlaces(Object.fromEntries(p.map((x) => [x.canal, x.enlace ?? ''])))
    }).catch((e) => setError(e.message))
  }, [inmueble.id])
  useEffect(() => { cargar() }, [cargar])

  const ejecutar = async (canal: CanalPublicacion, accion: () => Promise<unknown>) => {
    setTrabajando(canal); setError(null)
    try { await accion(); cargar(); alCambiar() } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo guardar. Intenta de nuevo.')
    } finally { setTrabajando(null) }
  }
  const activar = (canal: CanalPublicacion) => ejecutar(canal, () => api(`/inmuebles/${inmueble.id}/publicaciones/${canal}`, { method: 'PUT', body: JSON.stringify({ enlace: enlaces[canal] ?? '' }) }))
  const guardarEnlace = (canal: CanalPublicacion) => activar(canal)
  const retirar = (canal: CanalPublicacion) => ejecutar(canal, () => api(`/inmuebles/${inmueble.id}/publicaciones/${canal}/retirar`, { method: 'POST' }))
  const corregir = (canal: CanalPublicacion) => ejecutar(canal, () => api(`/inmuebles/${inmueble.id}/publicaciones/${canal}/precio-al-dia`, { method: 'POST' }))

  return (
    <section aria-labelledby="titulo-canales" className="rounded-panel border border-linea bg-white p-4 md:p-5">
      <h2 id="titulo-canales" className="text-lg font-semibold">Dónde está publicado</h2>
      <p className="mt-0.5 text-sm text-niebla">
        Velocity IA Estate no publica por ti: aquí llevas la cuenta de dónde está el anuncio para no dejar uno de un inmueble vendido ni con el precio viejo.
        Precio actual: <b className="text-tinta">{formatoPesos(precioActual)}</b>.
      </p>
      <ul className="mt-3 divide-y divide-linea rounded-control border border-linea">
        {CANALES_PUBLICACION.map((c) => {
          const a = anuncios.find((x) => x.canal === c.valor)
          const activo = !!a
          const idEnlace = `enlace-${c.valor}`
          return (
            <li key={c.valor} className="grid items-center gap-x-4 gap-y-2 px-3 py-2.5 sm:grid-cols-[9rem_minmax(0,1fr)_auto]">
              <label className="flex cursor-pointer items-center gap-2.5 text-sm font-medium text-tinta">
                <input type="checkbox" role="switch" checked={activo} disabled={trabajando === c.valor}
                  onChange={() => void (activo ? retirar(c.valor) : activar(c.valor))} className="size-4 accent-[var(--color-cobalto)]" />
                {c.texto}
              </label>
              {activo ? (
                <div className="flex min-w-0 flex-wrap items-center gap-2">
                  <label htmlFor={idEnlace} className="sr-only">Enlace del anuncio en {c.texto}</label>
                  <input id={idEnlace} value={enlaces[c.valor] ?? ''} onChange={(e) => setEnlaces({ ...enlaces, [c.valor]: e.target.value })}
                    onBlur={() => { if ((enlaces[c.valor] ?? '') !== (a?.enlace ?? '')) void guardarEnlace(c.valor) }}
                    placeholder="Enlace del anuncio (opcional)" className={`${claseInput} min-w-[12rem] flex-1 py-1.5 text-sm`} />
                  {esEnlaceWeb(a?.enlace) && <a href={a.enlace} target="_blank" rel="noopener noreferrer" className="text-sm font-medium text-cobalto hover:underline">Abrir</a>}
                </div>
              ) : <span className="text-sm text-niebla">Sin publicar</span>}
              <div className="flex flex-wrap items-center gap-2 text-sm sm:justify-end">
                {a && (a.precioDesactualizado ? (
                  <>
                    <span className="rounded-full bg-ambar-suave px-2.5 py-0.5 text-xs font-bold text-ambar">Dice {formatoPesos(a.precioPublicado)}</span>
                    <button type="button" disabled={trabajando === c.valor} onClick={() => void corregir(c.valor)} className={`${claseBotonSecundario} px-3 py-1.5`}>Ya lo corregí</button>
                  </>
                ) : (
                  <span className="rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-bold text-emerald-800">Al día · desde el {formatoFecha(a.publicadoEn)}</span>
                ))}
              </div>
            </li>
          )
        })}
      </ul>
      {error && <div className="mt-3"><Aviso tipo="error">{error}</Aviso></div>}
    </section>
  )
}

/** Dueño y anuncios en la ficha del inmueble (solo al editar). */
export function AnunciosInmueble({ inmuebleId }: { inmuebleId: number }) {
  const [inmueble, setInmueble] = useState<Inmueble | null>(null)
  const [version, setVersion] = useState(0)
  useEffect(() => { api<Inmueble>(`/inmuebles/${inmuebleId}`).then(setInmueble).catch(() => setInmueble(null)) }, [inmuebleId, version])
  if (!inmueble) return null
  return (
    <div className="mt-8 space-y-4">
      <RetirarAnuncios inmuebleId={inmuebleId} refrescar={version} alCambiar={() => setVersion((v) => v + 1)} />
      <SeccionDueno inmuebleId={inmuebleId} />
      <SeccionCanales inmueble={inmueble} alCambiar={() => setVersion((v) => v + 1)} />
    </div>
  )
}
