import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react'
import { api } from '../api/cliente'
import type { Marca, TipoLetra } from '../api/tipos'
import { useSesion } from '../sesion/Sesion'

const PILAS_DE_LETRA: Record<TipoLetra, string | null> = {
  MODERNA: null, // la de Predia (Archivo), la que ya define index.css
  CLASICA: 'Georgia, "Times New Roman", Times, serif',
  REDONDEADA: 'ui-rounded, "SF Pro Rounded", "Hiragino Maru Gothic ProN", "Arial Rounded MT Bold", Nunito, system-ui, sans-serif',
}

/**
 * Los valores con que una marca cambia los colores y la letra de Predia. Son las variables del tema de index.css, así que
 * todo lo que ya usa «bg-prusia», «text-cobalto»… cambia solo. Sin marca configurada devuelve null: se queda el diseño de Predia.
 */
export function variablesDeTema(marca: Marca | null): Record<string, string> | null {
  if (!marca?.configurada || !marca.paleta) return null
  const p = marca.paleta
  const vars: Record<string, string> = {
    '--color-prusia': p.oscuro,
    '--color-prusia-claro': p.accion,
    '--color-cobalto': p.accion,
    '--color-cobalto-hondo': p.accionHondo,
    '--color-cobalto-suave': p.suave,
    '--color-papel': p.papel,
    '--color-trazo': p.trazo,
  }
  const letra = PILAS_DE_LETRA[marca.tipoLetra]
  if (letra) vars['--font-sans'] = letra
  return vars
}

const TODAS = ['--color-prusia', '--color-prusia-claro', '--color-cobalto', '--color-cobalto-hondo', '--color-cobalto-suave', '--color-papel', '--color-trazo', '--font-sans']

function aplicarTema(marca: Marca | null) {
  const raiz = document.documentElement
  TODAS.forEach((v) => raiz.style.removeProperty(v))
  const vars = variablesDeTema(marca)
  if (vars) Object.entries(vars).forEach(([k, v]) => raiz.style.setProperty(k, v))
  document.title = marca?.configurada && marca.nombreComercial ? marca.nombreComercial : 'Predia'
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
  const nombre = configurada && marca?.nombreComercial ? marca.nombreComercial : 'Predia'
  return <ContextoMarca.Provider value={{ marca, nombre, configurada, recargar: cargar }}>{children}</ContextoMarca.Provider>
}

export function useMarca(): ValorMarca {
  const v = useContext(ContextoMarca)
  if (!v) throw new Error('useMarca debe usarse dentro de ProveedorMarca')
  return v
}
