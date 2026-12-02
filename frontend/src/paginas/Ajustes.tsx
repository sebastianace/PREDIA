import { useEffect, useState } from 'react'
import { api, ErrorApi } from '../api/cliente'
import type { Ajustes as TipoAjustes } from '../api/tipos'
import { Aviso, Campo, claseBotonPrimario, claseInput } from '../componentes/Formulario'

/** Un porcentaje como lo escribe una persona (30) a la fracción que guarda Predia (0,30), y de vuelta. */
const aPorcentaje = (f: number) => String(Math.round(f * 10000) / 100)
const aFraccion = (t: string) => Math.round(parseFloat(t.replace(',', '.')) * 100) / 10000

const OPCIONES: { valor: boolean; titulo: string; texto: string }[] = [
  { valor: false, titulo: 'Todos ven todos los clientes', texto: 'Para equipos pequeños que se reparten el trabajo: cualquier asesor puede atender a cualquier cliente.' },
  { valor: true, titulo: 'Cada asesor ve solo sus clientes', texto: 'Cada cliente tiene un asesor responsable. Un asesor ve y atiende solo los suyos; el administrador ve los de todos y puede pasarlos de un asesor a otro.' },
]

/** Ajustes de la inmobiliaria: cómo trabaja el equipo y los parámetros del seguimiento y de los cálculos. Solo el administrador. */
export function Ajustes() {
  const [original, setOriginal] = useState<TipoAjustes | null>(null)
  const [porAsesor, setPorAsesor] = useState(false)
  const [diasSin, setDiasSin] = useState('3')
  const [diasOferta, setDiasOferta] = useState('2')
  const [cuotaMax, setCuotaMax] = useState('30')
  const [inicial, setInicial] = useState('30')
  const [inicialVis, setInicialVis] = useState('20')
  const [plazo, setPlazo] = useState('20')
  const [alerta, setAlerta] = useState('7')
  const [correo, setCorreo] = useState('')
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)

  const cargar = (a: TipoAjustes) => {
    setOriginal(a); setPorAsesor(a.clientesPorAsesor); setDiasSin(String(a.diasSinContacto)); setDiasOferta(String(a.diasConOferta))
    setCuotaMax(aPorcentaje(a.pctCuotaMaxIngreso)); setInicial(aPorcentaje(a.pctCuotaInicial)); setInicialVis(aPorcentaje(a.pctCuotaInicialVis))
    setPlazo(String(a.plazoDefaultAnios)); setAlerta(String(a.diasAlertaVencimiento)); setCorreo(a.emailRemitente ?? '')
  }
  useEffect(() => { api<TipoAjustes>('/parametros').then(cargar).catch((e) => setError(e.message)) }, [])

  const guardar = async () => {
    if (!original) return
    setGuardando(true); setError(null); setAviso(null)
    try {
      // Se envía todo el objeto: lo que esta pantalla no edita (ciudades, similitud de la IA) se conserva tal cual.
      const guardado = await api<TipoAjustes>('/parametros', {
        method: 'PUT',
        body: JSON.stringify({
          ...original, clientesPorAsesor: porAsesor, diasSinContacto: parseInt(diasSin, 10), diasConOferta: parseInt(diasOferta, 10),
          pctCuotaMaxIngreso: aFraccion(cuotaMax), pctCuotaInicial: aFraccion(inicial), pctCuotaInicialVis: aFraccion(inicialVis),
          plazoDefaultAnios: parseInt(plazo, 10), diasAlertaVencimiento: parseInt(alerta, 10), emailRemitente: correo.trim() || null,
        }),
      })
      cargar(guardado)
      setAviso('Ajustes guardados.')
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudieron guardar los ajustes.')
    } finally { setGuardando(false) }
  }

  const numero = (etiqueta: string, valor: string, set: (v: string) => void, ayuda?: string) => (
    <Campo etiqueta={etiqueta} ayuda={ayuda}>
      {(id) => <input id={id} inputMode="decimal" value={valor} onChange={(e) => set(e.target.value)} className={claseInput} />}
    </Campo>
  )

  return (
    <div className="mx-auto max-w-3xl">
      <h1 className="ancha text-[32px] font-semibold leading-[1.05] md:text-5xl">Ajustes</h1>
      <p className="mt-1 text-niebla">Lo que cambia de una inmobiliaria a otra. Solo el administrador puede modificarlo.</p>

      {error && <div className="mt-4"><Aviso tipo="error">{error}</Aviso></div>}
      {!original && !error && <p className="mt-6 text-niebla">Cargando…</p>}

      {original && (
        <div className="mt-6 space-y-5">
          <section className="space-y-3 rounded-panel border border-linea bg-white p-4 md:p-5" aria-labelledby="t-equipo">
            <h2 id="t-equipo" className="text-lg font-semibold">Cómo trabaja tu equipo</h2>
            <div role="radiogroup" aria-labelledby="t-equipo" className="space-y-2">
              {OPCIONES.map((o) => (
                <label key={String(o.valor)} className="flex cursor-pointer items-start gap-3 rounded-control border border-linea px-3.5 py-3 has-[:checked]:border-cobalto has-[:checked]:bg-cobalto-suave">
                  <input type="radio" name="equipo" checked={porAsesor === o.valor} onChange={() => setPorAsesor(o.valor)} className="mt-1 accent-[var(--color-cobalto)]" />
                  <span><b className="block text-tinta">{o.titulo}</b><span className="text-sm text-grafito">{o.texto}</span></span>
                </label>
              ))}
            </div>
            {porAsesor !== original.clientesPorAsesor && (
              <Aviso tipo="info">
                {porAsesor ? 'Al guardar, cada asesor dejará de ver los clientes de los demás. Los clientes que ya existen quedan con el asesor que los registró; podrás cambiarlos desde la ficha de cada uno.'
                  : 'Al guardar, todos los asesores volverán a ver todos los clientes.'}
              </Aviso>
            )}
          </section>

          <section className="rounded-panel border border-linea bg-white p-4 md:p-5" aria-labelledby="t-seguimiento">
            <h2 id="t-seguimiento" className="text-lg font-semibold">Seguimiento de clientes</h2>
            <div className="mt-3 grid gap-4 sm:grid-cols-2">
              {numero('Días sin contacto para que aparezca en «A quién escribir hoy»', diasSin, setDiasSin)}
              {numero('Días con una oferta abierta', diasOferta, setDiasOferta, 'Con una oferta se vuelve a escribir antes. Nunca más que los días sin contacto.')}
            </div>
          </section>

          <section className="rounded-panel border border-linea bg-white p-4 md:p-5" aria-labelledby="t-credito">
            <h2 id="t-credito" className="text-lg font-semibold">Presupuesto y crédito</h2>
            <div className="mt-3 grid gap-4 sm:grid-cols-2">
              {numero('Cuota máxima, % del ingreso', cuotaMax, setCuotaMax)}
              {numero('Cuota inicial, % del valor', inicial, setInicial)}
              {numero('Cuota inicial de vivienda VIS, %', inicialVis, setInicialVis)}
              {numero('Plazo por defecto, años', plazo, setPlazo)}
              {numero('Avisar de documentos que vencen, días antes', alerta, setAlerta)}
              <Campo etiqueta="Correo desde el que se envía" ayuda="Debe ser de un dominio verificado en tu proveedor de correo.">
                {(id) => <input id={id} type="email" value={correo} onChange={(e) => setCorreo(e.target.value)} className={claseInput} />}
              </Campo>
            </div>
            <p className="mt-3 text-xs text-niebla">Los asesores ven estos valores reflejados en los cálculos; solo el administrador los cambia.</p>
          </section>

          {aviso && <Aviso tipo="info">{aviso}</Aviso>}
          <button type="button" disabled={guardando} onClick={() => void guardar()} className={claseBotonPrimario}>{guardando ? 'Guardando…' : 'Guardar ajustes'}</button>
        </div>
      )}
    </div>
  )
}
