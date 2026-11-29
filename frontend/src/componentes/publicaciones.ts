import type { CanalPublicacion } from '../api/tipos'

export const CANALES_PUBLICACION: { valor: CanalPublicacion; texto: string }[] = [
  { valor: 'MARKETPLACE', texto: 'Marketplace' },
  { valor: 'INSTAGRAM', texto: 'Instagram' },
  { valor: 'TIKTOK', texto: 'TikTok' },
  { valor: 'OTRO', texto: 'Otro' },
]
export const textoCanalPublicacion = (c: CanalPublicacion) => CANALES_PUBLICACION.find((x) => x.valor === c)?.texto ?? c

/** El enlace solo se muestra como vínculo si es http o https (el servidor ya lo exige; aquí es una segunda barrera). */
export const esEnlaceWeb = (e: string | null | undefined): e is string => !!e && /^https?:\/\//i.test(e)
