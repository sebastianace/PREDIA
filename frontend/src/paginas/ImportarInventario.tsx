import { useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, apiBlob, ErrorApi } from '../api/cliente'
import type { ReporteImportacion } from '../api/tipos'
import { Aviso, claseBotonPrimario, claseBotonSecundario } from '../componentes/Formulario'

/** Importa el inventario desde Excel guardado como CSV: primero se revisa todo, y al confirmar entra todo o no entra nada. */
export function ImportarInventario() {
  const entrada = useRef<HTMLInputElement>(null)
  const [archivo, setArchivo] = useState<File | null>(null)
  const [reporte, setReporte] = useState<ReporteImportacion | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [trabajando, setTrabajando] = useState(false)

  const descargarPlantilla = async () => {
    setError(null)
    try {
      const blob = await apiBlob('/inmuebles/importar/plantilla')
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = 'plantilla-inventario.csv'
      a.click()
      URL.revokeObjectURL(url)
    } catch {
      setError('No se pudo descargar la plantilla. Intenta de nuevo.')
    }
  }

  const enviar = async (confirmar: boolean) => {
    if (!archivo) return
    setTrabajando(true)
    setError(null)
    try {
      const datos = new FormData()
      datos.append('archivo', archivo)
      const r = await api<ReporteImportacion>(`/inmuebles/importar?confirmar=${confirmar}`, { method: 'POST', body: datos })
      setReporte(r)
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo leer el archivo.')
      if (confirmar) setReporte(null)
    } finally {
      setTrabajando(false)
    }
  }

  const elegir = (f: File | null) => { setArchivo(f); setReporte(null); setError(null) }
  const conErrores = reporte?.filas.filter((f) => f.errores.length > 0) ?? []

  return (
    <div className="mx-auto max-w-3xl">
      <Link to="/inventario" className="text-sm text-niebla hover:text-tinta">← Inventario</Link>
      <h1 className="ancha mt-1 text-[32px] font-semibold leading-[1.05] md:text-5xl">Importar inventario</h1>
      <p className="mt-1 text-niebla">
        Carga muchos inmuebles de una vez desde tu hoja de Excel. Primero se revisa todo sin guardar nada; si algo está mal te
        decimos en qué fila y qué columna.
      </p>

      <ol className="mt-6 space-y-4">
        <li className="rounded-panel border border-linea bg-white p-4 md:p-5">
          <h2 className="text-base font-semibold">1. Baja la plantilla</h2>
          <p className="mt-1 text-sm text-niebla">
            Trae las columnas y dos filas de ejemplo (una venta y un arriendo). Pega tus inmuebles debajo y borra los ejemplos.
            Los precios pueden ir como los escribes: <b className="text-tinta">$300.000.000</b>.
          </p>
          <button type="button" onClick={() => void descargarPlantilla()} className={`${claseBotonSecundario} mt-3`}>Descargar la plantilla</button>
        </li>

        <li className="rounded-panel border border-linea bg-white p-4 md:p-5">
          <h2 className="text-base font-semibold">2. Sube tu archivo</h2>
          <p className="mt-1 text-sm text-niebla">
            En Excel usa «Guardar como» y elige <b className="text-tinta">CSV UTF-8 (delimitado por comas)</b>. Hasta 1.000 inmuebles por archivo.
          </p>
          <div className="mt-3 flex flex-wrap items-center gap-3">
            <input ref={entrada} id="archivo-inventario" type="file" accept=".csv,text/csv" className="sr-only"
              onChange={(e) => elegir(e.target.files?.[0] ?? null)} />
            <label htmlFor="archivo-inventario" className={`${claseBotonSecundario} cursor-pointer`}>Elegir archivo</label>
            <span className="text-sm text-grafito">{archivo ? archivo.name : 'Ningún archivo elegido'}</span>
            <button type="button" disabled={!archivo || trabajando} onClick={() => void enviar(false)} className={claseBotonPrimario}>
              {trabajando && !reporte ? 'Revisando…' : 'Revisar el archivo'}
            </button>
          </div>
          {error && <div className="mt-3"><Aviso tipo="error">{error}</Aviso></div>}
        </li>

        {reporte && !reporte.importado && (
          <li className="rounded-panel border border-linea bg-white p-4 md:p-5" aria-live="polite">
            <h2 className="text-base font-semibold">3. Revisa el resultado</h2>
            <dl className="mt-3 flex flex-wrap gap-3">
              {[
                { n: reporte.totalFilas, t: 'Filas leídas', c: 'text-tinta' },
                { n: reporte.validas, t: 'Listas para importar', c: 'text-emerald-700' },
                { n: reporte.conErrores, t: 'Con errores', c: reporte.conErrores > 0 ? 'text-sello' : 'text-tinta' },
              ].map((x) => (
                <div key={x.t} className="min-w-[8.5rem] rounded-control border border-linea bg-papel/60 px-3 py-2">
                  <dd className={`ancha cifra text-2xl font-semibold leading-tight ${x.c}`}>{x.n}</dd>
                  <dt className="text-xs text-niebla">{x.t}</dt>
                </div>
              ))}
            </dl>

            {conErrores.length > 0 && (
              <div className="mt-4">
                <p role="alert" className="rounded-control bg-red-50 px-3 py-2 text-sm font-semibold text-sello">
                  Corrige estas filas en tu hoja y vuelve a subirla. Mientras haya errores no se importa ningún inmueble.
                </p>
                <ul className="mt-3 divide-y divide-linea rounded-control border border-linea text-sm">
                  {conErrores.slice(0, 50).map((f) => (
                    <li key={f.numero} className="px-3 py-2.5">
                      <div className="font-medium text-tinta">Fila {f.numero}{f.codigo && ` · ${f.codigo}`}{f.titulo && ` · ${f.titulo}`}</div>
                      <ul className="mt-1 list-disc pl-5 text-sello">
                        {f.errores.map((e) => <li key={e}>{e}</li>)}
                      </ul>
                    </li>
                  ))}
                </ul>
                {conErrores.length > 50 && <p className="mt-2 text-xs text-niebla">Se muestran las primeras 50 filas con errores de {conErrores.length}.</p>}
              </div>
            )}

            {reporte.conErrores === 0 && reporte.validas > 0 && (
              <div className="mt-4 space-y-3">
                <Aviso tipo="info">Todo está bien: {reporte.validas === 1 ? 'se importará 1 inmueble' : `se importarán ${reporte.validas} inmuebles`}. Entran como están en tu hoja; podrás editarlos después.</Aviso>
                <button type="button" disabled={trabajando} onClick={() => void enviar(true)} className={claseBotonPrimario}>
                  {trabajando ? 'Importando…' : `Importar ${reporte.validas} ${reporte.validas === 1 ? 'inmueble' : 'inmuebles'}`}
                </button>
              </div>
            )}
          </li>
        )}

        {reporte?.importado && (
          <li className="rounded-panel border border-emerald-700 bg-white p-4 md:p-5" aria-live="polite">
            <h2 className="text-base font-semibold text-emerald-800">
              Listo: se {reporte.creados === 1 ? 'importó 1 inmueble' : `importaron ${reporte.creados} inmuebles`}
            </h2>
            <p className="mt-1 text-sm text-niebla">
              La búsqueda por significado de los inmuebles nuevos tarda un poco la primera vez que alguien busca. Recuerda asignar
              el dueño y marcar dónde están publicados desde la ficha de cada uno.
            </p>
            <Link to="/inventario" className={`${claseBotonPrimario} mt-3 inline-block`}>Ver el inventario</Link>
          </li>
        )}
      </ol>
    </div>
  )
}
