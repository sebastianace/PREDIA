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
  return <span className={`ancha font-bold tracking-tight ${className}`} style={{ fontSize: Math.round(altura * 0.6) }}>{nombre}</span>
}
