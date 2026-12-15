import { useEffect, useRef, useState, type CSSProperties } from 'react'
import { api, ErrorApi } from '../api/cliente'
import type { Marca, PaletaMarca, TipoLetra } from '../api/tipos'
import { Aviso, Campo, claseBotonPrimario, claseBotonSecundario, claseInput } from '../componentes/Formulario'
import { iconoGenerado, useMarca, variablesDeTema } from '../marca/Marca'

const LETRAS: { valor: TipoLetra; texto: string; ayuda: string }[] = [
  { valor: 'MODERNA', texto: 'Moderna', ayuda: 'La de Velocity IA Estate: clara y fácil de leer en pantalla.' },
  { valor: 'CLASICA', texto: 'Clásica (con serifa)', ayuda: 'Como la de un logo tradicional. Usa la letra del sistema.' },
  { valor: 'REDONDEADA', texto: 'Redondeada', ayuda: 'Más amable y suave. Usa la letra del sistema: puede verse algo distinta según el equipo.' },
]
const COLOR_INICIAL = '#2358d6'
const esHex = (c: string) => /^#[0-9a-fA-F]{6}$/.test(c)

/** Una mini pantalla con la paleta y la letra elegidas, para ver cómo queda antes de guardar. */
function VistaPrevia({ paleta, letra, nombre, logo, transparente }: { paleta: PaletaMarca; letra: TipoLetra; nombre: string; logo: string | null; transparente: boolean }) {
  const vars = variablesDeTema({ configurada: true, paleta, tipoLetra: letra } as Marca) ?? {}
  const estilo = { ...vars, fontFamily: vars['--font-sans'] } as CSSProperties
  return (
    <div style={estilo} className="overflow-hidden rounded-panel border border-linea bg-papel text-grafito" aria-label="Vista previa">
      <div className="grid grid-cols-[7.5rem_1fr]">
        <div className="space-y-1 bg-prusia p-3 text-xs text-white">
          <div className="pb-2">
            {logo ? <img src={logo} alt={nombre} style={{ height: 30, width: 'auto', maxWidth: '100%', filter: transparente ? 'brightness(0) invert(1)' : undefined }} />
              : <b className="text-sm">{nombre || 'Tu marca'}</b>}
          </div>
          <div className="rounded px-2 py-1 opacity-80">Inicio</div>
          <div className="rounded bg-white/15 px-2 py-1 font-bold">Seguimiento</div>
          <div className="rounded px-2 py-1 opacity-80">Negocios</div>
        </div>
        <div className="space-y-2 p-3">
          <div className="rounded-control bg-prusia px-3 py-2 text-white"><b className="text-sm">A quién escribir hoy</b><div className="text-[11px] text-trazo">3 clientes esperan un mensaje</div></div>
          <div className="space-y-1.5 rounded-control border border-linea bg-white p-2.5 text-xs">
            <b className="text-tinta">Rosa Mantilla (ejemplo)</b>
            <div className="text-niebla">Quiere comprar · hasta $280.000.000</div>
            <span className="inline-block rounded-full bg-cobalto-suave px-2 py-0.5 text-[11px] font-bold text-cobalto">Marketplace</span>
            <div><span className="inline-block rounded-control bg-cobalto px-2.5 py-1 text-[11px] font-bold text-white">Preparar mensaje</span></div>
          </div>
        </div>
      </div>
    </div>
  )
}

/** Configuración → Marca: el nombre, el logo, el color y los datos de contacto de la inmobiliaria. Solo el administrador. */
export function MarcaConfig() {
  const { marca, configurada, recargar } = useMarca()
  const [nombre, setNombre] = useState('')
  const [subtitulo, setSubtitulo] = useState('')
  const [color, setColor] = useState(COLOR_INICIAL)
  const [letra, setLetra] = useState<TipoLetra>('MODERNA')
  const [whatsapp, setWhatsapp] = useState('')
  const [instagram, setInstagram] = useState('')
  const [tiktok, setTiktok] = useState('')
  const [facebook, setFacebook] = useState('')
  const [correo, setCorreo] = useState('')
  const [sitioWeb, setSitioWeb] = useState('')
  const [servicios, setServicios] = useState('')
  const [dominio, setDominio] = useState('')
  const [paleta, setPaleta] = useState<{ paleta: PaletaMarca; avisos: string[] } | null>(null)
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const entradaLogo = useRef<HTMLInputElement>(null)
  const entradaIcono = useRef<HTMLInputElement>(null)

  // Los datos se cargan una vez, cuando llega la marca; después manda lo que el administrador escribe.
  const cargado = useRef(false)
  useEffect(() => {
    if (!marca || cargado.current) return
    cargado.current = true
    setNombre(marca.nombreComercial ?? '')
    if (marca.configurada) {
      setSubtitulo(marca.subtitulo ?? ''); setColor(marca.colorPrincipal ?? COLOR_INICIAL); setLetra(marca.tipoLetra)
      setWhatsapp(marca.whatsapp ?? ''); setInstagram(marca.instagram ?? ''); setTiktok(marca.tiktok ?? '')
      setFacebook(marca.facebook ?? ''); setCorreo(marca.correo ?? ''); setSitioWeb(marca.sitioWeb ?? '')
      setServicios(marca.servicios.join('\n')); setDominio(marca.dominio ?? '')
    }
  }, [marca])

  // La paleta se calcula en el servidor (la misma regla que se guarda), con una pausa para no consultar en cada tecla.
  useEffect(() => {
    if (!esHex(color)) { setPaleta(null); return }
    const pausa = window.setTimeout(() => {
      api<{ paleta: PaletaMarca; avisos: string[] }>(`/marca/paleta?color=${encodeURIComponent(color)}`).then(setPaleta).catch(() => setPaleta(null))
    }, 300)
    return () => window.clearTimeout(pausa)
  }, [color])

  const guardar = async () => {
    setGuardando(true); setError(null); setAviso(null)
    try {
      await api<Marca>('/marca', {
        method: 'PUT',
        body: JSON.stringify({
          nombreComercial: nombre, subtitulo, colorPrincipal: color, tipoLetra: letra, whatsapp, instagram, tiktok, facebook,
          correo, sitioWeb, servicios: servicios.split('\n'), dominio,
        }),
      })
      await recargar()
      setAviso('Marca guardada. Ya se ve en toda la aplicación.')
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo guardar la marca.')
    } finally { setGuardando(false) }
  }

  const subirLogo = async (archivo: File) => {
    setError(null); setAviso(null)
    try {
      const datos = new FormData()
      datos.append('archivo', archivo)
      await api<Marca>('/marca/logo', { method: 'PUT', body: datos })
      await recargar()
      setAviso('Logo guardado.')
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo subir el logo.')
    } finally { if (entradaLogo.current) entradaLogo.current.value = '' }
  }

  const quitarLogo = async () => {
    setError(null)
    try { await api<Marca>('/marca/logo', { method: 'DELETE' }); await recargar() } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo quitar el logo.')
    }
  }

  const subirIcono = async (archivo: File) => {
    setError(null); setAviso(null)
    try {
      const datos = new FormData()
      datos.append('archivo', archivo)
      await api<Marca>('/marca/icono', { method: 'PUT', body: datos })
      await recargar()
      setAviso('Ícono guardado. Si no lo ves en la pestaña, recarga la página.')
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo subir el ícono.')
    } finally { if (entradaIcono.current) entradaIcono.current.value = '' }
  }

  const quitarIcono = async () => {
    setError(null)
    try { await api<Marca>('/marca/icono', { method: 'DELETE' }); await recargar() } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo quitar el ícono.')
    }
  }

  const campo = (etiqueta: string, valor: string, set: (v: string) => void, props: { ayuda?: string; placeholder?: string; type?: string } = {}) => (
    <Campo etiqueta={etiqueta} ayuda={props.ayuda}>
      {(id) => <input id={id} type={props.type ?? 'text'} value={valor} placeholder={props.placeholder} onChange={(e) => set(e.target.value)} className={claseInput} />}
    </Campo>
  )

  return (
    <div className="mx-auto max-w-5xl">
      <h1 className="ancha text-[32px] font-semibold leading-[1.05] md:text-5xl">Marca</h1>
      <p className="mt-1 max-w-2xl text-niebla">
        El nombre, el logo y los colores de tu inmobiliaria. Se ven en la aplicación, en la hoja impresa, en los portales de tus clientes y en la firma de los correos.
      </p>

      <div className="mt-6 grid gap-5 lg:grid-cols-[minmax(0,1.1fr)_minmax(0,1fr)]">
        <section className="space-y-4 rounded-panel border border-linea bg-white p-4 md:p-5" aria-labelledby="t-marca">
          <h2 id="t-marca" className="text-lg font-semibold">Marca</h2>
          {campo('Nombre comercial', nombre, setNombre, { placeholder: 'Helen Rodríguez' })}
          {campo('Subtítulo (opcional)', subtitulo, setSubtitulo, { placeholder: 'Asesora Inmobiliaria' })}

          <div>
            <div className="mb-1.5 text-sm font-medium text-tinta">Logo</div>
            <div className="flex flex-wrap items-center gap-3 rounded-control border border-dashed border-linea bg-papel/60 p-3">
              {marca?.logo ? (
                <>
                  <img src={marca.logo} alt="Logo actual" className="h-11 w-auto rounded bg-white p-1" />
                  {marca.logoTransparente && <span className="inline-flex rounded bg-prusia p-1.5"><img src={marca.logo} alt="" className="h-8 w-auto" style={{ filter: 'brightness(0) invert(1)' }} /></span>}
                </>
              ) : <span className="text-sm text-niebla">Sin logo todavía.</span>}
              <input ref={entradaLogo} id="logo-marca" type="file" accept="image/png,image/jpeg,image/gif" className="sr-only" disabled={!configurada}
                onChange={(e) => { const f = e.target.files?.[0]; if (f) void subirLogo(f) }} />
              <label htmlFor="logo-marca" className={`${claseBotonSecundario} ${configurada ? 'cursor-pointer' : 'cursor-not-allowed opacity-60'}`}>{marca?.logo ? 'Cambiar logo' : 'Subir logo'}</label>
              {marca?.logo && <button type="button" onClick={() => void quitarLogo()} className="text-sm text-niebla hover:text-sello">Quitar</button>}
            </div>
            <p className="mt-1.5 text-xs text-niebla">
              {configurada ? 'PNG con fondo transparente (lo mejor), JPG o GIF; hasta 2 MB. Sube el logo con sus colores: sobre las franjas de color Velocity IA Estate lo muestra en blanco.'
                : 'Guarda primero el nombre y el color; después podrás subir el logo.'}
            </p>
            {marca?.logo && !marca.logoTransparente && (
              <p className="mt-1.5 text-xs text-ambar">Este logo tiene fondo propio, así que se muestra dentro de una tarjeta blanca. Con fondo transparente se integra mejor.</p>
            )}
          </div>

          <div>
            <div className="mb-1.5 text-sm font-medium text-tinta">Ícono</div>
            <div className="flex flex-wrap items-center gap-3 rounded-control border border-dashed border-linea bg-papel/60 p-3">
              <img src={marca?.iconoVersion ? `/api/marca/icono/192?v=${encodeURIComponent(marca.iconoVersion)}` : iconoGenerado(nombre || 'Velocity IA Estate', paleta?.paleta.accion ?? '#0b2545')}
                alt="Ícono actual" className="h-11 w-11 rounded-lg border border-linea bg-white" />
              <input ref={entradaIcono} id="icono-marca" type="file" accept="image/png,image/jpeg,image/gif" className="sr-only" disabled={!configurada}
                onChange={(e) => { const f = e.target.files?.[0]; if (f) void subirIcono(f) }} />
              <label htmlFor="icono-marca" className={`${claseBotonSecundario} ${configurada ? 'cursor-pointer' : 'cursor-not-allowed opacity-60'}`}>{marca?.iconoVersion ? 'Cambiar ícono' : 'Subir ícono'}</label>
              {marca?.iconoVersion && <button type="button" onClick={() => void quitarIcono()} className="text-sm text-niebla hover:text-sello">Quitar</button>}
            </div>
            <p className="mt-1.5 text-xs text-niebla">
              {configurada ? 'Una imagen cuadrada (mínimo 192 × 192 px, PNG, JPG o GIF) para la pestaña del navegador y la pantalla de inicio del celular. Sin ícono se usan las iniciales del nombre.'
                : 'Guarda primero el nombre y el color; después podrás subir el ícono.'}
            </p>
          </div>

          <div>
            <Campo etiqueta="Color principal">
              {(id) => (
                <div className="flex items-center gap-3">
                  <input aria-label="Elegir color" type="color" value={esHex(color) ? color : COLOR_INICIAL} onChange={(e) => setColor(e.target.value)} className="h-11 w-14 cursor-pointer rounded-control border border-linea bg-white p-1" />
                  <input id={id} value={color} onChange={(e) => setColor(e.target.value)} maxLength={7} className={`${claseInput} max-w-[9rem] font-mono`} />
                </div>
              )}
            </Campo>
            {paleta && (
              <>
                <ul className="mt-3 flex flex-wrap gap-2" aria-label="Paleta calculada">
                  {([['Marca', paleta.paleta.marca, 'logo y franjas'], ['Oscuro', paleta.paleta.oscuro, 'menú y paneles'], ['Acción', paleta.paleta.accion, 'botones'], ['Suave', paleta.paleta.suave, 'fondos y etiquetas']] as const).map(([t, c, u]) => (
                    <li key={t} className="w-[5.6rem] overflow-hidden rounded-control border border-linea text-[11px] text-grafito">
                      <i className="block h-9" style={{ background: c }} />
                      <span className="block px-1.5 py-1 leading-tight"><b>{t}</b><br />{c}<br />{u}</span>
                    </li>
                  ))}
                </ul>
                {paleta.avisos.map((a) => <p key={a} className="mt-2 text-xs text-ambar">{a}</p>)}
              </>
            )}
          </div>

          <div>
            <div className="mb-1.5 text-sm font-medium text-tinta">Tipo de letra</div>
            <div role="radiogroup" aria-label="Tipo de letra" className="space-y-1.5">
              {LETRAS.map((l) => (
                <label key={l.valor} className="flex cursor-pointer items-start gap-2.5 rounded-control border border-linea px-3 py-2 text-sm has-[:checked]:border-cobalto has-[:checked]:bg-cobalto-suave">
                  <input type="radio" name="letra" checked={letra === l.valor} onChange={() => setLetra(l.valor)} className="mt-1 accent-[var(--color-cobalto)]" />
                  <span><b className="text-tinta">{l.texto}</b><span className="block text-xs text-niebla">{l.ayuda}</span></span>
                </label>
              ))}
            </div>
          </div>
        </section>

        <div className="space-y-5">
          <section className="space-y-4 rounded-panel border border-linea bg-white p-4 md:p-5" aria-labelledby="t-contacto">
            <h2 id="t-contacto" className="text-lg font-semibold">Datos que salen en documentos y portales</h2>
            {campo('WhatsApp', whatsapp, setWhatsapp, { placeholder: '311 877 7719' })}
            <div className="grid gap-4 sm:grid-cols-2">
              {campo('Instagram', instagram, setInstagram, { placeholder: '@usuario' })}
              {campo('TikTok', tiktok, setTiktok, { placeholder: 'usuario' })}
            </div>
            {campo('Facebook', facebook, setFacebook)}
            <div className="grid gap-4 sm:grid-cols-2">
              {campo('Correo', correo, setCorreo, { type: 'email' })}
              {campo('Sitio web (opcional)', sitioWeb, setSitioWeb, { placeholder: 'Déjalo vacío si no tienes' })}
            </div>
            <Campo etiqueta="Lo que ofreces (hasta 4 líneas)" ayuda="Una por renglón. Salen al pie de la hoja impresa.">
              {(id) => <textarea id={id} rows={4} value={servicios} onChange={(e) => setServicios(e.target.value)} className={claseInput} />}
            </Campo>
            {campo('Dirección propia (opcional)', dominio, setDominio, { placeholder: 'helen.predia.co', ayuda: 'Con ella, el ingreso muestra tu marca antes de iniciar sesión. Pídela a quien administra Velocity IA Estate.' })}
          </section>

          {paleta && <VistaPrevia paleta={paleta.paleta} letra={letra} nombre={nombre} logo={marca?.logo ?? null} transparente={!!marca?.logoTransparente} />}
        </div>
      </div>

      <div className="mt-5 space-y-3">
        {error && <Aviso tipo="error">{error}</Aviso>}
        {aviso && <Aviso tipo="info">{aviso}</Aviso>}
        <button type="button" disabled={guardando || nombre.trim() === '' || !esHex(color)} onClick={() => void guardar()} className={claseBotonPrimario}>
          {guardando ? 'Guardando…' : 'Guardar marca'}
        </button>
      </div>
    </div>
  )
}
