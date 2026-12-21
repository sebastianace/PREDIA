import { useMemo, type CSSProperties } from 'react'

interface Props {
  /** La misma semilla da la misma red: un inmueble, una red. */
  semilla?: number
  ancho?: number
  alto?: number
  /** Cuánta red se dibuja (más niveles, más nodos). */
  niveles?: number
  /** Multiplica el grosor del trazo: las miniaturas necesitan líneas más gruesas para no verse como ruido. */
  grosor?: number
  /** Si es true, las líneas se trazan una vez al entrar (solo para el momento principal de una pantalla). */
  trazar?: boolean
  className?: string
}

/** Números pseudoaleatorios repetibles: la misma semilla da siempre la misma red. */
function generador(semilla: number) {
  let s = (Math.abs(Math.floor(semilla)) % 2147483646) + 1
  return () => {
    s = (s * 16807) % 2147483647
    return (s - 1) / 2147483646
  }
}

interface Red {
  nodos: { x: number; y: number; r: number }[]
  enlaces: { d: string; i: number }[]
  rejilla: string
}

function construirRed(semilla: number, ancho: number, alto: number, niveles: number): Red {
  const azar = generador(semilla)
  const cantidad = Math.max(6, Math.round(niveles * 1.6))
  const nodos = Array.from({ length: cantidad }, () => ({
    x: ancho * (0.04 + azar() * 0.92),
    y: alto * (0.06 + azar() * 0.88),
    r: 1.6 + azar() * 2.6,
  }))
  const enlaces: { d: string; i: number }[] = []
  const vistos = new Set<string>()
  nodos.forEach((a, i) => {
    // Cada nodo se une a sus dos vecinos más cercanos: una red que se lee, no una maraña.
    const cercanos = nodos.map((b, j) => ({ j, dist: (a.x - b.x) ** 2 + (a.y - b.y) ** 2 }))
      .filter((c) => c.j !== i).sort((p, q) => p.dist - q.dist).slice(0, 2)
    cercanos.forEach(({ j }) => {
      const clave = i < j ? `${i}-${j}` : `${j}-${i}`
      if (vistos.has(clave)) return
      vistos.add(clave)
      const b = nodos[j]
      const cx = (a.x + b.x) / 2 + (azar() - 0.5) * ancho * 0.06
      const cy = (a.y + b.y) / 2 + (azar() - 0.5) * alto * 0.06
      enlaces.push({ d: `M${a.x.toFixed(1)},${a.y.toFixed(1)} Q${cx.toFixed(1)},${cy.toFixed(1)} ${b.x.toFixed(1)},${b.y.toFixed(1)}`, i: enlaces.length })
    })
  })
  const paso = Math.max(ancho, alto) / 14
  let rejilla = ''
  for (let x = paso; x < ancho; x += paso) rejilla += `M${x.toFixed(1)},0V${alto}`
  for (let y = paso; y < alto; y += paso) rejilla += `M0,${y.toFixed(1)}H${ancho}`
  return { nodos, enlaces, rejilla }
}

/**
 * Textura de red de nodos (la identidad visual, inspirada en Velocity IA Estate): una rejilla tenue con nodos unidos por líneas. Hereda el
 * color del texto (`currentColor`), así que sirve igual sobre el azul oscuro (líneas claras) que sobre el papel. Es
 * decorativa: no se anuncia.
 */
export function Terreno({ semilla = 7, ancho = 1000, alto = 700, niveles = 14, grosor = 1, trazar = false, className = '' }: Props) {
  const red = useMemo(() => construirRed(semilla, ancho, alto, niveles), [semilla, ancho, alto, niveles])
  return (
    <svg viewBox={`0 0 ${ancho} ${alto}`} preserveAspectRatio="xMidYMid slice" className={className} fill="none"
      stroke="currentColor" strokeLinecap="round" aria-hidden="true">
      <path d={red.rejilla} strokeWidth={0.5 * grosor} opacity={0.18} />
      {red.enlaces.map((e) => (
        <path key={e.i} d={e.d} pathLength={1} strokeWidth={0.9 * grosor} opacity={0.5}
          className={trazar ? 'curva' : undefined} style={trazar ? ({ '--retraso': `${e.i * 60}ms` } as CSSProperties) : undefined} />
      ))}
      {red.nodos.map((n, i) => (
        <g key={i}>
          <circle cx={n.x} cy={n.y} r={n.r * 3.2 * grosor} fill="currentColor" stroke="none" opacity={0.08} />
          <circle cx={n.x} cy={n.y} r={n.r * grosor} fill="currentColor" stroke="none" opacity={0.75} />
        </g>
      ))}
    </svg>
  )
}
