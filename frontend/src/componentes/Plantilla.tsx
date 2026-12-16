import { Avatar } from './Avatar'
import { useEffect, useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router-dom'
import { api } from '../api/cliente'
import type { Bandeja, ExtrasInventario, FirmasProximas } from '../api/tipos'
import { useSesion } from '../sesion/Sesion'
import { AvisoIa } from './AvisoIa'
import { Terreno } from './Terreno'
import { LogoMarca } from './LogoMarca'
import { Icono, type NombreIcono } from './Iconos'

// En escritorio van todas en la barra lateral; en celular, las principales abajo y el resto en "Más".
const todas: { ruta: string; nombre: string; icono: NombreIcono; principal: boolean; soloAdmin?: boolean }[] = [
  { ruta: '/', nombre: 'Inicio', icono: 'inicio', principal: true },
  { ruta: '/seguimiento', nombre: 'Seguimiento', icono: 'telefono', principal: true },
  { ruta: '/negocios', nombre: 'Negocios', icono: 'negocios', principal: true },
  { ruta: '/firmas', nombre: 'Firmas', icono: 'reloj', principal: false },
  { ruta: '/inventario', nombre: 'Inventario', icono: 'inventario', principal: true },
  { ruta: '/clientes', nombre: 'Clientes', icono: 'clientes', principal: false },
  { ruta: '/asistente', nombre: 'Asistente', icono: 'asistente', principal: false },
  { ruta: '/reduccion', nombre: 'Reducción', icono: 'reduccion', principal: false },
  { ruta: '/recordatorios', nombre: 'Recordatorios', icono: 'recordatorios', principal: false },
  { ruta: '/expedientes', nombre: 'Expedientes', icono: 'expediente', principal: false },
  { ruta: '/tasas', nombre: 'Tasas', icono: 'tasas', principal: false },
  { ruta: '/requisitos', nombre: 'Requisitos', icono: 'requisitos', principal: false },
  { ruta: '/equipo', nombre: 'Equipo', icono: 'barras', principal: false, soloAdmin: true },
  { ruta: '/usuarios', nombre: 'Usuarios', icono: 'clientes', principal: false, soloAdmin: true },
  { ruta: '/ajustes', nombre: 'Ajustes', icono: 'escudo', principal: false, soloAdmin: true },
  { ruta: '/marca', nombre: 'Marca', icono: 'chispa', principal: false, soloAdmin: true },
  { ruta: '/perfil', nombre: 'Mi perfil', icono: 'usuario', principal: false },
]

const fotoDe = (u: { id: number; fotoVersion?: string | null } | null) => (u ? { ruta: `/perfil/usuarios/${u.id}/foto`, version: u.fotoVersion } : undefined)

export function Plantilla() {
  const { usuario, cerrar } = useSesion()
  const secciones = todas.filter((s) => !s.soloAdmin || usuario?.rol === 'ADMIN')
  const [menuAbierto, setMenuAbierto] = useState(false)
  const [masAbierto, setMasAbierto] = useState(false)
  const { pathname } = useLocation()
  // Cuántos clientes esperan un mensaje hoy: se vuelve a consultar al cambiar de pantalla (p. ej. tras registrar un contacto).
  const [pendientes, setPendientes] = useState(0)
  // Y cuántas firmas cercanas tienen documentos por resolver.
  const [firmasEnRiesgo, setFirmasEnRiesgo] = useState(0)
  // Y cuántos anuncios hay que retirar o corregir.
  const [anunciosPorCorregir, setAnunciosPorCorregir] = useState(0)
  useEffect(() => {
    api<Bandeja>('/seguimiento/hoy').then((b) => setPendientes(b.pendientes.length)).catch(() => setPendientes(0))
    api<FirmasProximas>('/firmas-proximas').then((f) => setFirmasEnRiesgo(f.requierenAtencion)).catch(() => setFirmasEnRiesgo(0))
    api<ExtrasInventario>('/inventario/extras').then((e) => setAnunciosPorCorregir(e.resumen.paraRetirar + e.resumen.precioViejo)).catch(() => setAnunciosPorCorregir(0))
  }, [pathname])
  const secundariaActiva = secciones.some((x) => !x.principal && pathname.startsWith(x.ruta))
  useEffect(() => { setMasAbierto(false) }, [pathname])

  return (
    <div className="min-h-dvh md:flex">
      {/* Barra lateral en escritorio */}
      <aside className="sticky top-0 isolate hidden h-dvh w-64 shrink-0 flex-col overflow-hidden bg-gradient-to-b from-prusia to-[#060a14] text-white md:flex">
        <Terreno semilla={959} ancho={400} alto={900} niveles={10} className="absolute inset-0 -z-10 size-full text-trazo opacity-[0.16]" />
        <div className="px-7 pb-8 pt-8"><LogoMarca sobre="oscuro" altura={44} /></div>
        <nav className="flex min-h-0 flex-1 flex-col gap-0.5 overflow-y-auto px-4" aria-label="Secciones">
          {secciones.map((s) => (
            <NavLink key={s.ruta} to={s.ruta} end={s.ruta === '/'}
              className={({ isActive }) =>
                `relative flex items-center gap-3 rounded-control px-3 py-2.5 text-[15px] transition-colors ${
                  isActive ? 'bg-white/[0.08] font-medium text-white ring-1 ring-inset ring-white/10 before:absolute before:inset-y-2 before:-left-4 before:w-[3px] before:rounded-r before:bg-cian [&_svg]:text-cian'
                    : 'text-white/65 hover:bg-white/5 hover:text-white'}`}>
              <Icono nombre={s.icono} />
              {s.nombre}
              {s.ruta === '/inventario' && anunciosPorCorregir > 0 && (
                <span className="cifra ml-auto rounded-full bg-sello px-2 py-px text-xs font-semibold text-white" aria-label={`${anunciosPorCorregir} anuncios por corregir`}>{anunciosPorCorregir}</span>
              )}
              {s.ruta === '/firmas' && firmasEnRiesgo > 0 && (
                <span className="cifra ml-auto rounded-full bg-sello px-2 py-px text-xs font-semibold text-white" aria-label={`${firmasEnRiesgo} firmas con documentos por resolver`}>{firmasEnRiesgo}</span>
              )}
              {s.ruta === '/seguimiento' && pendientes > 0 && (
                <span className="cifra ml-auto rounded-full bg-sello px-2 py-px text-xs font-semibold text-white" aria-label={`${pendientes} clientes por escribir`}>{pendientes}</span>
              )}
            </NavLink>
          ))}
        </nav>
        <div className="flex items-center gap-3 border-t border-white/10 px-6 py-5">
          <Avatar nombre={usuario?.nombre ?? ''} tono="blanco" tamano="grande" foto={fotoDe(usuario)} />
          <div className="min-w-0 flex-1 text-sm">
            <div className="truncate font-medium">{usuario?.nombre}</div>
            <div className="truncate text-white/55">{usuario?.inmobiliaria}</div>
          </div>
          <button onClick={cerrar} title="Cerrar sesión" aria-label="Cerrar sesión"
            className="rounded-control p-1.5 text-white/60 hover:bg-white/10 hover:text-white">
            <Icono nombre="salir" />
          </button>
        </div>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        {/* Encabezado en celular */}
        <header className="sticky top-0 z-20 flex items-center justify-between bg-gradient-to-r from-prusia to-prusia-claro px-4 pb-3 pt-[max(0.75rem,env(safe-area-inset-top))] text-white md:hidden">
          <LogoMarca sobre="oscuro" altura={32} />
          <div className="relative">
            <button onClick={() => setMenuAbierto((v) => !v)} aria-expanded={menuAbierto} aria-label="Tu cuenta"
              className="rounded-full">
              <Avatar nombre={usuario?.nombre ?? ''} tono="blanco" tamano="grande" foto={fotoDe(usuario)} />
            </button>
            {menuAbierto && (
              <div className="absolute right-0 top-11 w-60 rounded-panel border border-linea bg-white p-4 text-sm text-grafito shadow-[0_12px_32px_-12px_rgb(11_37_69/0.35)]">
                <div className="font-medium text-tinta">{usuario?.nombre}</div>
                <div className="text-niebla">{usuario?.inmobiliaria}</div>
                <button onClick={cerrar} className="mt-3 flex items-center gap-2 font-medium text-cobalto">
                  <Icono nombre="salir" className="size-4" /> Cerrar sesión
                </button>
              </div>
            )}
          </div>
        </header>
        <AvisoIa />
        <main className="flex-1 px-4 pb-28 pt-6 md:px-10 md:pb-12 md:pt-10">
          <Outlet />
        </main>
      </div>

      {/* Navegación inferior en celular: al alcance del pulgar durante las visitas */}
      {masAbierto && (
        <div className="fixed inset-x-0 bottom-[calc(3.9rem+env(safe-area-inset-bottom))] z-20 border-t border-linea bg-white p-2 shadow-[0_-12px_32px_-16px_rgb(11_37_69/0.35)] md:hidden">
          <ul className="grid grid-cols-2 gap-1">
            {secciones.filter((x) => !x.principal).map((x) => (
              <li key={x.ruta}>
                <NavLink to={x.ruta} className={({ isActive }) =>
                  `flex items-center gap-3 rounded-control px-3 py-3 text-sm ${isActive ? 'bg-papel font-semibold text-tinta' : 'text-grafito'}`}>
                  <Icono nombre={x.icono} className="size-5 text-niebla" />
                  {x.nombre}
                </NavLink>
              </li>
            ))}
          </ul>
        </div>
      )}
      <nav aria-label="Secciones"
        className="fixed inset-x-0 bottom-0 z-30 flex border-t border-linea bg-white/95 pb-[env(safe-area-inset-bottom)] backdrop-blur md:hidden">
        {secciones.filter((x) => x.principal).map((x) => (
          <NavLink key={x.ruta} to={x.ruta} end={x.ruta === '/'}
            className={({ isActive }) =>
              `relative flex flex-1 flex-col items-center gap-1 pb-2 pt-2.5 text-xs ${
                isActive ? 'font-semibold text-tinta before:absolute before:inset-x-8 before:top-0 before:h-[3px] before:rounded-b before:degradado'
                  : 'text-niebla'}`}>
            <span className="relative">
              <Icono nombre={x.icono} className="size-6" />
              {x.ruta === '/seguimiento' && pendientes > 0 && (
                <span className="cifra absolute -right-2.5 -top-1.5 rounded-full bg-sello px-1.5 text-[10px] font-semibold leading-4 text-white" aria-label={`${pendientes} clientes por escribir`}>{pendientes}</span>
              )}
            </span>
            {x.nombre}
          </NavLink>
        ))}
        <button onClick={() => setMasAbierto((v) => !v)} aria-expanded={masAbierto}
          className={`relative flex flex-1 flex-col items-center gap-1 pb-2 pt-2.5 text-xs ${masAbierto || secundariaActiva ? 'font-semibold text-tinta' : 'text-niebla'}`}>
          <Icono nombre="mas" className="size-6" />
          Más
        </button>
      </nav>
    </div>
  )
}
