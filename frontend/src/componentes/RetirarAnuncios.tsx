import { useCallback, useEffect, useState } from 'react'
import { api, ErrorApi } from '../api/cliente'
import type { Inmueble, Publicacion } from '../api/tipos'
import { Aviso } from './Formulario'
import { esEnlaceWeb, textoCanalPublicacion } from './publicaciones'
import { formatoFecha } from '../formato'

/**
 * «Retira los anuncios»: aparece cuando un inmueble ya no está disponible (vendido, separado o arrendado) y sigue
 * anunciado. Predia no puede borrar los anuncios: lista dónde están y el asesor marca «Ya lo retiré» canal por canal.
 * `refrescar` cambia cuando algo pudo haber cambiado el estado del inmueble (por ejemplo, al cerrar un negocio).
 */
export function RetirarAnuncios({ inmuebleId, refrescar, alCambiar }: { inmuebleId: number; refrescar?: unknown; alCambiar?: () => void }) {
  const [inmueble, setInmueble] = useState<Inmueble | null>(null)
  const [anuncios, setAnuncios] = useState<Publicacion[]>([])
  const [error, setError] = useState<string | null>(null)
  const [trabajando, setTrabajando] = useState<string | null>(null)

  const cargar = useCallback(() => {
    Promise.all([api<Inmueble>(`/inmuebles/${inmuebleId}`), api<Publicacion[]>(`/inmuebles/${inmuebleId}/publicaciones`)])
      .then(([i, p]) => { setInmueble(i); setAnuncios(p) })
      .catch(() => { setInmueble(null); setAnuncios([]) })
  }, [inmuebleId])
  useEffect(() => { cargar() }, [cargar, refrescar])

  const retirar = async (canal: Publicacion['canal']) => {
    setTrabajando(canal)
    setError(null)
    try {
      await api(`/inmuebles/${inmuebleId}/publicaciones/${canal}/retirar`, { method: 'POST' })
      cargar()
      alCambiar?.()
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo marcar como retirado. Intenta de nuevo.')
    } finally {
      setTrabajando(null)
    }
  }

  if (!inmueble || inmueble.estado === 'DISPONIBLE' || anuncios.length === 0) return null
  const motivo = inmueble.estado === 'VENDIDO' ? 'ya está vendido' : inmueble.estado === 'ARRENDADO' ? 'ya está arrendado' : 'está separado'

  return (
    <section aria-labelledby={`retirar-${inmuebleId}`} className="mt-6 rounded-panel border border-sello bg-white p-4 md:p-5">
      <h2 id={`retirar-${inmuebleId}`} role="alert" className="rounded-control bg-red-50 px-3 py-2 text-[15px] font-semibold text-sello">
        {inmueble.titulo} {motivo} y sigue anunciado. Retira {anuncios.length === 1 ? 'el anuncio' : 'los anuncios'} para no atender a quien pregunte por él.
      </h2>
      <ul className="mt-3 divide-y divide-linea">
        {anuncios.map((a) => (
          <li key={a.canal} className="flex flex-wrap items-center gap-x-4 gap-y-2 py-2.5 text-sm">
            <b className="w-28 shrink-0">{textoCanalPublicacion(a.canal)}</b>
            <span className="min-w-0 flex-1 truncate text-niebla">
              {esEnlaceWeb(a.enlace)
                ? <a href={a.enlace} target="_blank" rel="noopener noreferrer" className="text-cobalto hover:underline">{a.enlace}</a>
                : 'Sin enlace guardado'}
            </span>
            <span className="text-niebla">Desde el {formatoFecha(a.publicadoEn)}</span>
            <button type="button" disabled={trabajando === a.canal} onClick={() => void retirar(a.canal)}
              className="whitespace-nowrap rounded-control bg-tinta px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-prusia disabled:cursor-not-allowed disabled:bg-niebla">
              Ya lo retiré
            </button>
          </li>
        ))}
      </ul>
      <p className="mt-2 text-xs text-niebla">Velocity IA Estate no puede borrar los anuncios por ti: abre el enlace, retíralo y vuelve a marcar «Ya lo retiré».</p>
      {error && <div className="mt-3"><Aviso tipo="error">{error}</Aviso></div>}
    </section>
  )
}
