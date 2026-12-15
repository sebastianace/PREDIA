import { useEffect, useId, useState } from 'react'
import { useNavigate } from 'react-router-dom'

/** Color de un nodo: los tres del degradado de la marca, o ámbar / rojo para lo que pide atención. */
export type TonoNodo = 'cian' | 'cobalto' | 'violeta' | 'alerta' | 'peligro'

export interface Nodo {
  etiqueta: string
  /** Una cifra dentro del nodo (en el Inicio); sin cifra, el nodo es solo un punto (en el ingreso). */
  valor?: number | string
  tono: TonoNodo
  /** A dónde lleva al tocarlo. */
  a?: string
  /** Lo que lee un lector de pantalla, p. ej. «12 inmuebles disponibles». */
  descripcion?: string
}

const colores: Record<TonoNodo, string> = {
  cian: 'var(--color-cian)',
  cobalto: 'var(--color-cobalto)',
  violeta: 'var(--color-violeta)',
  alerta: '#e0a03a',
  peligro: '#e5484d',
}

const ANCHO = 760
const ALTO = 330
const CX = ANCHO / 2
const CY = ALTO / 2

function usaMovimientoReducido() {
  const [reducir, setReducir] = useState(() => typeof window !== 'undefined' && window.matchMedia?.('(prefers-reduced-motion: reduce)').matches)
  useEffect(() => {
    const m = window.matchMedia?.('(prefers-reduced-motion: reduce)')
    if (!m) return
    const cambio = () => setReducir(m.matches)
    m.addEventListener('change', cambio)
    return () => m.removeEventListener('change', cambio)
  }, [])
  return reducir
}

/**
 * El mapa de nodos de la identidad: una casa al centro y, a los lados, nodos unidos por líneas por las que viajan puntos de
 * luz. En el Inicio cada nodo es una cifra real del día y lleva a su pantalla. Con «reducir movimiento» queda quieto.
 */
export function MapaNodos({ izquierda, derecha, etiqueta, className = '' }: {
  izquierda: Nodo[]
  derecha: Nodo[]
  /** Describe el mapa completo para lectores de pantalla. Sin etiqueta, el mapa es decorativo y se ignora. */
  etiqueta?: string
  className?: string
}) {
  const id = useId().replace(/:/g, '')
  const navegar = useNavigate()
  const reducir = usaMovimientoReducido()

  const ubicar = (lista: Nodo[], lado: 'i' | 'd') => lista.map((n, i) => {
    const y = lista.length === 1 ? CY : 48 + (i * (ALTO - 96)) / (lista.length - 1)
    const x = lado === 'i' ? (i % 2 ? 150 : 70) : (i % 2 ? 610 : 690)
    return { ...n, x, y, lado, clave: `${lado}${i}` }
  })
  const nodos = [...ubicar(izquierda, 'i'), ...ubicar(derecha, 'd')]
  const conCifra = nodos.some((n) => n.valor !== undefined)

  return (
    <svg viewBox={`0 0 ${ANCHO} ${ALTO}`} className={`block h-auto w-full ${className}`} role={etiqueta ? 'group' : undefined} aria-label={etiqueta || undefined} aria-hidden={etiqueta ? undefined : true}>
      <defs>
        <linearGradient id={`centro${id}`} x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="var(--color-cobalto)" />
          <stop offset="1" stopColor="var(--color-violeta)" />
        </linearGradient>
      </defs>

      {nodos.map((n, i) => {
        const dir = n.x < CX ? 1 : -1
        const c1 = n.x + dir * Math.abs(CX - n.x) * 0.55
        const c2 = CX - dir * Math.abs(CX - n.x) * 0.35
        const ruta = `ruta${id}${n.clave}`
        return (
          <g key={`l${n.clave}`} aria-hidden="true">
            <path id={ruta} d={`M${n.x},${n.y} C${c1},${n.y} ${c2},${CY} ${CX},${CY}`} fill="none" stroke={colores[n.tono]}
              strokeOpacity={0.5} strokeWidth={1.4} strokeDasharray="3 6"
              className={reducir ? undefined : 'mapa-flujo'} style={{ animationDelay: `${i * -0.3}s` }} />
            {!reducir && (
              <circle r={3} fill={colores[n.tono]} opacity={0.95}>
                <animateMotion dur={`${3 + (i % 3) * 0.8}s`} repeatCount="indefinite" begin={`-${i * 0.9 + 0.4}s`}
                  keyPoints={n.lado === 'd' ? '1;0' : '0;1'} keyTimes="0;1" calcMode="linear">
                  <mpath href={`#${ruta}`} />
                </animateMotion>
              </circle>
            )}
          </g>
        )
      })}

      <g transform={`translate(${CX},${CY})`} aria-hidden="true">
        <circle r={62} fill="none" stroke="var(--color-cian)" strokeOpacity={0.4} className={reducir ? undefined : 'mapa-latido'} />
        <circle r={48} fill="none" stroke="var(--color-violeta)" strokeOpacity={0.4} className={reducir ? undefined : 'mapa-latido'}
          style={{ animationDelay: '0.9s' }} />
        <circle r={34} fill={`url(#centro${id})`} stroke="rgb(255 255 255 / 0.35)" />
        <g transform="translate(-14,-14) scale(1.17)" fill="none" stroke="white" strokeWidth={2} strokeLinecap="round" strokeLinejoin="round">
          <path d="M3 11l9-7 9 7" /><path d="M5 10v10h14V10" />
        </g>
      </g>

      {nodos.map((n) => {
        const activo = Boolean(n.a)
        const ir = () => n.a && navegar(n.a)
        return (
          <g key={n.clave} transform={`translate(${n.x},${n.y})`}
            className={activo ? 'cursor-pointer outline-none [&:focus-visible_.anillo]:stroke-white [&:focus-visible_.anillo]:[stroke-width:3]' : undefined}
            role={activo ? 'link' : undefined} tabIndex={activo ? 0 : undefined}
            aria-label={activo ? (n.descripcion ?? `${n.valor ?? ''} ${n.etiqueta}`.trim()) : undefined}
            aria-hidden={activo ? undefined : true}
            onClick={activo ? ir : undefined}
            onKeyDown={activo ? (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); ir() } } : undefined}>
            <circle r={conCifra ? 31 : 20} fill={colores[n.tono]} opacity={0.14} className={reducir ? undefined : 'mapa-latido'} />
            <circle className="anillo" r={conCifra ? 22 : 11} fill="#0b1222" stroke={colores[n.tono]} strokeWidth={2} />
            {n.valor !== undefined
              ? <text textAnchor="middle" dominantBaseline="central" fill="white" style={{ font: '700 17px var(--font-sans)' }}>{n.valor}</text>
              : <circle r={4.5} fill={colores[n.tono]} />}
            <text y={conCifra ? 44 : 30} textAnchor="middle" fill="#cfe0ff"
              style={{ font: '600 10.5px var(--font-mono)', letterSpacing: '0.12em', textTransform: 'uppercase' }}>{n.etiqueta}</text>
          </g>
        )
      })}
    </svg>
  )
}
