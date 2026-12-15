/**
 * El saludo de voz al iniciar sesión: «Te damos la bienvenida, Helen». Usa la voz del propio dispositivo (no se envía nada
 * a ningún servicio) y cada persona puede silenciarlo; la preferencia queda en este navegador.
 */
const CLAVE = 'velocity.saludoVoz'

export function vozDisponible(): boolean {
  return typeof window !== 'undefined' && 'speechSynthesis' in window && 'SpeechSynthesisUtterance' in window
}

export function saludoActivado(): boolean {
  try {
    return localStorage.getItem(CLAVE) !== 'no'
  } catch {
    return true
  }
}

export function guardarSaludo(activado: boolean) {
  try {
    localStorage.setItem(CLAVE, activado ? 'si' : 'no')
  } catch {
    // Sin almacenamiento (modo privado): la preferencia dura hasta cerrar la pestaña.
  }
}

/**
 * Se llama en el mismo toque de «Ingresar», antes de esperar al servidor: algunos navegadores (Safari del iPhone) solo
 * dejan hablar si la voz arrancó con un toque de la persona.
 */
export function prepararVoz() {
  if (!vozDisponible() || !saludoActivado()) return
  try {
    window.speechSynthesis.cancel()
    const silencio = new SpeechSynthesisUtterance(' ')
    silencio.volume = 0
    window.speechSynthesis.speak(silencio)
  } catch {
    // Si el navegador no deja, simplemente no hay saludo.
  }
}

function vozEnEspanol(): SpeechSynthesisVoice | undefined {
  const voces = window.speechSynthesis.getVoices()
  const preferidas = ['es-CO', 'es-MX', 'es-US', 'es-419', 'es-ES']
  for (const idioma of preferidas) {
    const v = voces.find((x) => x.lang.replace('_', '-').toLowerCase() === idioma.toLowerCase())
    if (v) return v
  }
  return voces.find((x) => x.lang.toLowerCase().startsWith('es'))
}

/** Dice «Te damos la bienvenida, <nombre>». Usa solo el primer nombre. */
export function saludar(nombreCompleto: string) {
  if (!vozDisponible() || !saludoActivado()) return
  const nombre = nombreCompleto.trim().split(/\s+/)[0] ?? ''
  try {
    const frase = new SpeechSynthesisUtterance(nombre ? `Te damos la bienvenida, ${nombre}` : 'Te damos la bienvenida')
    frase.lang = 'es-CO'
    const voz = vozEnEspanol()
    if (voz) frase.voice = voz
    frase.rate = 1
    frase.pitch = 1
    window.speechSynthesis.speak(frase)
  } catch {
    // El saludo es un detalle: si falla, el ingreso sigue igual.
  }
}
