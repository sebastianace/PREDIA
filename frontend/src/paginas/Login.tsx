import { useState, type FormEvent } from 'react'
import { useSesion } from '../sesion/Sesion'
import { LogoMarca } from '../componentes/LogoMarca'
import { MapaNodos, type Nodo } from '../componentes/MapaNodos'
import { useMarca } from '../marca/Marca'
import { GRUPO, PRODUCTO } from '../producto'
import { guardarSaludo, prepararVoz, saludar, saludoActivado, vozDisponible } from '../sesion/saludoVoz'

const campo =
  'w-full rounded-[12px] border border-linea bg-white px-3.5 py-3 text-base text-tinta outline-none transition-colors placeholder:text-niebla focus:border-cobalto focus:ring-4 focus:ring-cobalto-suave'

// En el ingreso todavía no hay datos: el mapa muestra de qué trata la aplicación.
const izquierda: Nodo[] = [
  { etiqueta: 'Inventario', tono: 'cian' }, { etiqueta: 'Clientes', tono: 'cobalto' },
  { etiqueta: 'Documentos', tono: 'violeta' }, { etiqueta: 'Firmas', tono: 'cian' },
]
const derecha: Nodo[] = [
  { etiqueta: 'Negocios', tono: 'cobalto' }, { etiqueta: 'Seguimiento', tono: 'violeta' },
  { etiqueta: 'Recordatorios', tono: 'cian' }, { etiqueta: 'Cierres', tono: 'cobalto' },
]

function IconoVoz({ activo }: { activo: boolean }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.9} strokeLinecap="round" strokeLinejoin="round" className="size-4" aria-hidden="true">
      <path d="M11 5 6 9H3v6h3l5 4V5Z" />
      {activo ? <><path d="M15.5 8.5a5 5 0 0 1 0 7" /><path d="M18.5 5.5a9 9 0 0 1 0 13" /></> : <path d="m16 9 6 6M22 9l-6 6" />}
    </svg>
  )
}

export function Login() {
  const { iniciar } = useSesion()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)
  const [voz, setVoz] = useState(saludoActivado)
  const { configurada } = useMarca()

  const enviar = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    setEnviando(true)
    prepararVoz() // en el mismo toque: algunos celulares solo dejan hablar así
    try {
      const usuario = await iniciar(email, password)
      saludar(usuario.nombre)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo iniciar sesión. Revisa tu conexión e intenta de nuevo.')
    } finally {
      setEnviando(false)
    }
  }

  const cambiarVoz = () => {
    const nuevo = !voz
    setVoz(nuevo)
    guardarSaludo(nuevo)
  }

  return (
    <div className="grid min-h-dvh bg-white md:grid-cols-[1.15fr_1fr]">
      <section className="relative isolate flex flex-col justify-between gap-6 overflow-hidden bg-gradient-to-br from-prusia to-[#060a14] px-6 pb-8 pt-7 text-white md:px-12 md:py-10">
        <div className="rejilla absolute inset-0 -z-20 opacity-60 [mask-image:radial-gradient(70%_90%_at_50%_40%,#000,transparent)]" aria-hidden="true" />
        <div className="absolute inset-0 -z-10 bg-[radial-gradient(60%_70%_at_15%_10%,color-mix(in_srgb,var(--color-cobalto)_38%,transparent),transparent_60%),radial-gradient(50%_60%_at_95%_100%,color-mix(in_srgb,var(--color-violeta)_40%,transparent),transparent_60%)]" aria-hidden="true" />
        <LogoMarca sobre="oscuro" altura={46} />

        <MapaNodos izquierda={izquierda} derecha={derecha} className="hidden max-w-2xl md:block" />

        <div>
          <div className="rotulo mb-3 flex items-center gap-3 text-[11px] text-cian" aria-hidden="true">
            <span className="h-px w-7 bg-current" />
            Todo en un solo lugar
          </div>
          <h2 className="ancha max-w-xl text-[28px] font-semibold leading-[1.06] text-white md:text-[44px]">
            Sabe qué le falta a cada negocio <span className="texto-degradado">para firmar</span>
          </h2>
          <p className="mt-3 max-w-md text-[15px] leading-relaxed text-[#b9c6e0] md:mt-4 md:text-lg">
            Expedientes, inventario y cierres de negocio de tu inmobiliaria, a mano durante cada visita.
          </p>
          <ul className="mt-5 hidden flex-wrap gap-2 md:flex" aria-label="Lo que hace la aplicación">
            {['Documentos al día', 'Recordatorios con tu aprobación', 'Nada sale solo'].map((t) => (
              <li key={t} className="rotulo flex items-center gap-2 rounded-full border border-white/10 bg-white/[0.07] px-3 py-1.5 text-[10.5px] text-[#dbe6ff]">
                <span className="size-1.5 rounded-full bg-cian" aria-hidden="true" />{t}
              </li>
            ))}
          </ul>
        </div>
      </section>

      <section className="flex items-start justify-center px-6 py-10 md:items-center md:px-14">
        <form onSubmit={enviar} className="w-full max-w-sm" noValidate>
          <div className="rotulo flex items-center gap-3 text-[11px] text-cobalto" aria-hidden="true"><span className="h-px w-7 bg-current" />Bienvenida</div>
          <h1 className="ancha mt-2 text-[28px] font-semibold leading-tight md:text-[30px]">Ingresa a tu cuenta</h1>
          <p className="mt-2 text-niebla">Usa el correo que te asignó tu inmobiliaria.</p>

          <label className="rotulo mb-1.5 mt-8 block text-[11px] text-niebla" htmlFor="email">Correo</label>
          <input id="email" type="email" autoComplete="username" required value={email}
            onChange={(e) => setEmail(e.target.value)} placeholder="nombre@inmobiliaria.com" className={campo} />

          <label className="rotulo mb-1.5 mt-5 block text-[11px] text-niebla" htmlFor="password">Contraseña</label>
          <input id="password" type="password" autoComplete="current-password" required value={password}
            onChange={(e) => setPassword(e.target.value)} className={campo} />

          {error && (
            <p role="alert" className="mt-5 rounded-r-[10px] border-l-2 border-sello bg-red-50 px-3 py-2 text-sm text-red-800">{error}</p>
          )}

          <button type="submit" disabled={enviando || !email || !password}
            className="degradado-boton mt-7 flex w-full items-center justify-center gap-2 rounded-full py-3.5 font-semibold text-white shadow-[0_12px_26px_-14px_var(--color-cobalto)] transition-[filter] hover:brightness-110 disabled:cursor-not-allowed disabled:bg-none disabled:bg-niebla disabled:shadow-none">
            {enviando ? 'Ingresando…' : 'Ingresar'}
            {!enviando && <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" className="size-4" aria-hidden="true"><path d="M5 12h14M13 6l6 6-6 6" /></svg>}
          </button>

          {vozDisponible() && (
            <button type="button" onClick={cambiarVoz} aria-pressed={voz}
              className="mx-auto mt-5 flex items-center gap-2 rounded-full px-3 py-1.5 text-sm text-niebla transition-colors hover:bg-papel hover:text-tinta">
              <IconoVoz activo={voz} />
              {voz ? 'Saludo de voz al entrar: activado' : 'Saludo de voz al entrar: silenciado'}
            </button>
          )}

          {!configurada && (
            <p className="rotulo mt-10 text-center text-[10.5px] text-niebla">
              {PRODUCTO} <span aria-hidden="true">·</span> una idea de <span className="texto-degradado">{GRUPO}</span>
            </p>
          )}
        </form>
      </section>
    </div>
  )
}
