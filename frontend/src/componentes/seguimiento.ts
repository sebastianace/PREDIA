import type { CanalContacto, EstadoSeguimiento, FuenteCliente, MotivoSeguimiento } from '../api/tipos'

export const FUENTES: { valor: FuenteCliente; texto: string }[] = [
  { valor: 'MARKETPLACE', texto: 'Facebook Marketplace' },
  { valor: 'TIKTOK', texto: 'TikTok' },
  { valor: 'INSTAGRAM', texto: 'Instagram' },
  { valor: 'REFERIDO', texto: 'Referido' },
  { valor: 'OTRO', texto: 'Otro' },
]
export const textoFuente = (f: FuenteCliente) => FUENTES.find((x) => x.valor === f)?.texto ?? f

export const ESTADOS: { valor: EstadoSeguimiento; texto: string }[] = [
  { valor: 'NUEVO', texto: 'Nuevo' },
  { valor: 'CONVERSANDO', texto: 'Conversando' },
  { valor: 'VISITA_HECHA', texto: 'Visita hecha' },
  { valor: 'CON_OFERTA', texto: 'Con oferta' },
  { valor: 'COMPRADO', texto: 'Comprado' },
  { valor: 'DESCARTADO', texto: 'Descartado' },
]
export const textoEstado = (e: EstadoSeguimiento) => ESTADOS.find((x) => x.valor === e)?.texto ?? e

export const CANALES: { valor: CanalContacto; texto: string }[] = [
  { valor: 'WHATSAPP', texto: 'WhatsApp' },
  { valor: 'LLAMADA', texto: 'Llamada' },
  { valor: 'VISITA', texto: 'Visita' },
  { valor: 'OTRO', texto: 'Otro' },
]
export const textoCanal = (c: CanalContacto) => CANALES.find((x) => x.valor === c)?.texto ?? c

/** Por qué el cliente está en la bandeja, dicho como lo diría el asesor. */
export function textoMotivo(motivo: MotivoSeguimiento, dias: number): string {
  const hace = dias === 0 ? 'hoy' : dias === 1 ? 'hace 1 día' : `hace ${dias} días`
  switch (motivo) {
    case 'SIN_PRIMER_MENSAJE': return `Sin primer mensaje (llegó ${hace})`
    case 'VISITA_SIN_RESPUESTA': return `Visita hecha: sin respuesta ${hace}`
    case 'OFERTA_SIN_MOVIMIENTO': return `Oferta sin movimiento ${hace}`
    default: return `Sin contacto ${hace}`
  }
}

/** Las más urgentes (oferta y visita) en rojo; el resto, en ámbar. */
export const esUrgente = (motivo: MotivoSeguimiento) => motivo === 'OFERTA_SIN_MOVIMIENTO' || motivo === 'VISITA_SIN_RESPUESTA'
