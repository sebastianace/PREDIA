import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react'
import { api } from '../api/cliente'
import type { Marca, TipoLetra } from '../api/tipos'
import { useSesion } from '../sesion/Sesion'
import { PRODUCTO } from '../producto'

const PILAS_DE_LETRA: Record<TipoLetra, string | null> = {
  MODERNA: null, // la de la base (Inter), la que ya define index.css
  CLASICA: 'Georgia, "Times New Roman", Times, serif',
  REDONDEADA: 'ui-rounded, "SF Pro Rounded", "Hiragino Maru Gothic ProN", "Arial Rounded MT Bold", Nunito, system-ui, sans-serif',
}

/**
 * Los valores con que una marca cambia los colores y la letra de la base. Son las variables del tema de index.css, así que
 * todo lo que ya usa «text-cobalto», «degradado»… cambia solo. El azul marino del menú y de los paneles es de la base y
 * no cambia: la marca pone el color de acción y el degradado. Sin marca configurada devuelve null: se queda el diseño base.
 */
export function variablesDeTema(marca: Marca | null): Record<string, string> | null {
  if (!marca?.configurada || !marca.paleta) return null
  const p = marca.paleta
  const vars: Record<string, string> = {
    '--color-cobalto': p.accion,
    '--color-cobalto-hondo': p.accionHondo,
    '--color-cobalto-suave': p.suave,
    // El degradado de la marca: su color aclarado → su color de acción → su tono oscuro.
    '--color-cian': `color-mix(in srgb, ${p.marca} 72%, white)`,
    '--color-violeta': p.oscuro,
  }
  const letra = PILAS_DE_LETRA[marca.tipoLetra]
  if (letra) vars['--font-sans'] = letra
  return vars
}

const TODAS = ['--color-cobalto', '--color-cobalto-hondo', '--color-cobalto-suave', '--color-cian', '--color-violeta', '--font-sans']

function aplicarTema(marca: Marca | null) {
  const raiz = document.documentElement
  TODAS.forEach((v) => raiz.style.removeProperty(v))
  const vars = variablesDeTema(marca)
  if (vars) Object.entries(vars).forEach(([k, v]) => raiz.style.setProperty(k, v))
  document.title = marca?.configurada && marca.nombreComercial ? marca.nombreComercial : PRODUCTO
  aplicarIdentidad(marca)
}

/** Las iniciales para el ícono de pestaña cuando la inmobiliaria no subió uno: hasta dos letras del nombre. */
export function iniciales(nombre: string): string {
  const palabras = nombre.trim().split(/\s+/).filter((p) => /\p{L}/u.test(p))
  const letras = palabras.length >= 2 ? palabras[0][0] + palabras[1][0] : (palabras[0] ?? 'P').slice(0, 2)
  return letras.toUpperCase()
}

/** Un ícono sencillo (cuadrado redondeado del color de la marca con sus iniciales) para la pestaña, sin subir nada. */
export function iconoGenerado(nombre: string, color: string): string {
  const texto = iniciales(nombre).replace(/[<>&"']/g, '')
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64"><rect width="64" height="64" rx="14" fill="${color}"/>`
    + `<text x="32" y="43" font-family="Georgia,serif" font-size="30" font-weight="700" fill="#fff" text-anchor="middle">${texto}</text></svg>`
  return `data:image/svg+xml,${encodeURIComponent(svg)}`
}

function enlace(rel: string, atributos: Record<string, string> | null) {
  document.head.querySelectorAll(`link[rel="${rel}"][data-marca]`).forEach((n) => n.remove())
  if (!atributos) return
  const l = document.createElement('link')
  l.rel = rel
  l.setAttribute('data-marca', '1')
  Object.entries(atributos).forEach(([k, v]) => l.setAttribute(k, v))
  document.head.appendChild(l)
}

/** La pestaña del navegador y la pantalla de inicio del celular: ícono propio si lo subió; si no, sus iniciales; sin marca, el de Predia. */
function aplicarIdentidad(marca: Marca | null) {
  const meta = document.head.querySelector('meta[name="theme-color"]')
  if (!marca?.configurada || !marca.paleta) {
    enlace('icon', null)
    enlace('apple-touch-icon', null)
    meta?.setAttribute('content', '#0b2545')
    return
  }
  meta?.setAttribute('content', marca.paleta.oscuro)
  if (marca.iconoVersion) {
    const v = encodeURIComponent(marca.iconoVersion)
    enlace('icon', { type: 'image/png', sizes: '192x192', href: `/api/marca/icono/192?v=${v}` })
    enlace('apple-touch-icon', { href: `/api/marca/icono/192?v=${v}` })
  } else {
    enlace('icon', { type: 'image/svg+xml', href: iconoGenerado(marca.nombreComercial ?? PRODUCTO, marca.paleta.accion) })
    enlace('apple-touch-icon', null)
  }
}

interface ValorMarca {
  marca: Marca | null
  /** El nombre con que se presenta la inmobiliaria: el de su marca o, sin marca, «Predia». */
  nombre: string
  configurada: boolean
  recargar: () => Promise<void>
}

const ContextoMarca = createContext<ValorMarca | null>(null)

/** Carga la marca (la pública antes de iniciar sesión, la de la inmobiliaria del usuario después) y aplica su tema. */
export function ProveedorMarca({ children }: { children: ReactNode }) {
  const { usuario, cargando } = useSesion()
  const [marca, setMarca] = useState<Marca | null>(null)

  const cargar = useCallback(async () => {
    try {
      setMarca(await api<Marca>(usuario ? '/marca' : '/marca/publica'))
    } catch {
      setMarca(null)
    }
  }, [usuario])

  useEffect(() => { if (!cargando) void cargar() }, [cargando, cargar])
  useEffect(() => { aplicarTema(marca) }, [marca])

  const configurada = !!marca?.configurada
  const nombre = configurada && marca?.nombreComercial ? marca.nombreComercial : PRODUCTO
  return <ContextoMarca.Provider value={{ marca, nombre, configurada, recargar: cargar }}>{children}</ContextoMarca.Provider>
}

export function useMarca(): ValorMarca {
  const v = useContext(ContextoMarca)
  if (!v) throw new Error('useMarca debe usarse dentro de ProveedorMarca')
  return v
}
