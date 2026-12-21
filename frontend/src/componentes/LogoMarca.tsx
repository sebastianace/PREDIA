import { useMarca } from '../marca/Marca'

/**
 * El logo de la inmobiliaria o, si no tiene, su nombre. Sobre un fondo oscuro un logo transparente se muestra en blanco; uno
 * con fondo propio va dentro de una tarjeta blanca para que no se vea un recuadro raro.
 */
export function LogoMarca({ sobre, altura = 36, className = '' }: { sobre: 'oscuro' | 'claro'; altura?: number; className?: string }) {
  const { marca, nombre, configurada } = useMarca()
  if (configurada && marca?.logo) {
    const imagen = (
      <img src={marca.logo} alt={nombre} draggable={false} className={className}
        style={{ height: altura, width: 'auto', maxWidth: '100%', display: 'block', objectFit: 'contain', alignSelf: 'flex-start',
          filter: sobre === 'oscuro' && marca.logoTransparente ? 'brightness(0) invert(1)' : undefined }} />
    )
    return sobre === 'oscuro' && !marca.logoTransparente
      ? <span className="inline-flex self-start rounded-control bg-white p-1.5">{imagen}</span>
      : imagen
  }
  // Sin logo: un cuadro con el degradado de la marca y una casa, junto al nombre y el subtítulo.
  const lado = Math.round(altura * 0.8)
  const subtitulo = configurada ? marca?.subtitulo : 'Gestión inmobiliaria'
  return (
    <span className={`inline-flex items-center gap-2.5 ${className}`}>
      <span aria-hidden="true" className="degradado-boton grid shrink-0 place-items-center rounded-[28%] shadow-[inset_0_0_0_1px_rgb(255_255_255/0.2)]"
        style={{ width: lado, height: lado }}>
        <svg viewBox="0 0 24 24" fill="none" stroke="white" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round"
          style={{ width: lado * 0.56, height: lado * 0.56 }}>
          <path d="M3 11l9-7 9 7" /><path d="M5 10v10h14V10" />
        </svg>
      </span>
      <span className="min-w-0 leading-tight">
        <span className="ancha block truncate font-semibold" style={{ fontSize: Math.round(altura * 0.42) }}>{nombre}</span>
        {subtitulo && altura >= 36 && <span className="rotulo block truncate text-[9.5px] opacity-60">{subtitulo}</span>}
      </span>
    </span>
  )
}
