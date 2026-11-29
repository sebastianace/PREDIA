import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/cliente'
import type { EstadoInmueble as Estado, ExtrasInventario, Inmueble } from '../api/tipos'
import { estilosEstado } from '../componentes/EstadoInmueble'
import { FotoDeInmueble } from '../componentes/FotoInmueble'
import { Terreno } from '../componentes/Terreno'
import { claseBotonPrimario } from '../componentes/Formulario'
import { Icono } from '../componentes/Iconos'
import { textoCanalPublicacion } from '../componentes/publicaciones'
import { formatoPesos } from '../formato'

type Filtro = 'TODOS' | Estado | 'PARA_RETIRAR' | 'PRECIO_VIEJO'
const filtros: Filtro[] = ['TODOS', 'DISPONIBLE', 'SEPARADO', 'ARRENDADO', 'VENDIDO', 'PARA_RETIRAR', 'PRECIO_VIEJO']
const fondoEstado: Record<Estado, string> = {
  DISPONIBLE: 'bg-prusia', SEPARADO: 'bg-prusia-claro', ARRENDADO: 'bg-prusia-claro', VENDIDO: 'bg-grafito',
}
const nombreFiltro = (f: Filtro) =>
  f === 'TODOS' ? 'Todos' : f === 'PARA_RETIRAR' ? 'Para retirar' : f === 'PRECIO_VIEJO' ? 'Precio viejo' : `${estilosEstado[f].nombre}s`

export function Inventario() {
  const [inmuebles, setInmuebles] = useState<Inmueble[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [filtro, setFiltro] = useState<Filtro>('TODOS')
  const [extras, setExtras] = useState<ExtrasInventario | null>(null)

  useEffect(() => {
    api<Inmueble[]>('/inmuebles').then(setInmuebles).catch((e) => setError(e.message))
    // Dueño y anuncios: si fallan, la lista sigue funcionando sin ellos.
    api<ExtrasInventario>('/inventario/extras').then(setExtras).catch(() => setExtras(null))
  }, [])

  const alertaDe = (i: Inmueble) => extras?.porInmueble[String(i.id)]?.alerta ?? null
  const coincide = (i: Inmueble, f: Filtro) =>
    f === 'TODOS' ? true : f === 'PARA_RETIRAR' ? alertaDe(i) === 'RETIRAR' : f === 'PRECIO_VIEJO' ? alertaDe(i) === 'PRECIO_VIEJO' : i.estado === f
  const visibles = (inmuebles ?? []).filter((i) => coincide(i, filtro))
  const cuantos = (f: Filtro) => (inmuebles ?? []).filter((i) => coincide(i, f)).length
  const porCorregir = extras ? extras.resumen.paraRetirar + extras.resumen.precioViejo : 0
  // Los filtros de anuncios solo aparecen cuando hay algo que corregir (o ya están elegidos).
  const filtrosVisibles = filtros.filter((f) => (f !== 'PARA_RETIRAR' && f !== 'PRECIO_VIEJO') || cuantos(f) > 0 || f === filtro)

  return (
    <div className="mx-auto max-w-5xl">
      <div className="flex items-start justify-between gap-4">
        <div>
          <h1 className="ancha text-[32px] font-semibold leading-[1.05] md:text-5xl">Inventario</h1>
          <p className="mt-1 text-niebla">
            {inmuebles ? `${inmuebles.length} inmuebles de tu inmobiliaria` : 'Cargando inmuebles…'}
          </p>
        </div>
        <div className="flex shrink-0 flex-wrap items-center justify-end gap-2">
          <Link to="/inventario/importar" className="whitespace-nowrap rounded-control border border-linea bg-white px-4 py-2.5 text-sm font-medium text-tinta transition-colors hover:border-niebla">Importar desde Excel</Link>
          <Link to="/inventario/nuevo" className={`${claseBotonPrimario} shrink-0`}>Nuevo inmueble</Link>
        </div>
      </div>

      {extras && porCorregir > 0 && (
        <div role="status" className="mt-5 flex flex-wrap items-center justify-between gap-3 rounded-panel border border-sello bg-white px-4 py-3 text-sm">
          <span className="text-tinta">
            <b className="text-sello">{porCorregir === 1 ? '1 anuncio por corregir.' : `${porCorregir} anuncios por corregir.`}</b>{' '}
            {extras.resumen.paraRetirar > 0 && `${extras.resumen.paraRetirar === 1 ? '1 inmueble que ya no está disponible sigue publicado' : `${extras.resumen.paraRetirar} inmuebles que ya no están disponibles siguen publicados`}`}
            {extras.resumen.paraRetirar > 0 && extras.resumen.precioViejo > 0 && ' y '}
            {extras.resumen.precioViejo > 0 && `${extras.resumen.precioViejo === 1 ? '1 anuncio tiene' : `${extras.resumen.precioViejo} anuncios tienen`} el precio viejo`}.
          </span>
          <button type="button" onClick={() => setFiltro(extras.resumen.paraRetirar > 0 ? 'PARA_RETIRAR' : 'PRECIO_VIEJO')}
            className="whitespace-nowrap rounded-control bg-cobalto px-4 py-2 text-sm font-semibold text-white hover:bg-cobalto-hondo">
            {extras.resumen.paraRetirar > 0 ? 'Ver los que hay que retirar' : 'Ver los de precio viejo'}
          </button>
        </div>
      )}

      <div role="tablist" aria-label="Filtrar por estado"
        className="-mx-4 mt-6 flex gap-2 overflow-x-auto px-4 pb-1 [scrollbar-width:none] md:mx-0 md:px-0">
        {filtrosVisibles.map((f) => {
          const activo = f === filtro
          return (
            <button key={f} role="tab" aria-selected={activo} onClick={() => setFiltro(f)}
              className={`flex shrink-0 items-center gap-2 rounded-full border px-3.5 py-1.5 text-sm transition-colors ${
                activo ? 'border-tinta bg-tinta font-medium text-white' : 'border-linea bg-white text-grafito hover:border-niebla'}`}>
              {nombreFiltro(f)}
              <span className={`cifra text-xs ${activo ? 'text-white/70' : 'text-niebla'}`}>{cuantos(f)}</span>
            </button>
          )
        })}
      </div>

      {error && <p role="alert" className="mt-6 border-l-2 border-red-600 bg-red-50 px-3 py-2 text-sm text-red-800">{error}</p>}

      <ul className="mt-6 grid gap-4 lg:grid-cols-2">
        {visibles.map((i) => {
          const fueraDeOferta = i.estado === 'VENDIDO' || i.estado === 'ARRENDADO'
          const extra = extras?.porInmueble[String(i.id)]
          return (
            <li key={i.id} className="flex flex-col overflow-hidden rounded-panel border border-linea bg-white">
              <div className={`relative isolate flex h-40 items-start justify-between gap-3 overflow-hidden p-4 text-white ${fondoEstado[i.estado]}`}>
                <Terreno semilla={i.id * 31 + 7} niveles={10} className="absolute inset-0 -z-20 size-full text-trazo opacity-70" />
                <FotoDeInmueble inmuebleId={i.id} foto={i.foto} tam="grande" velo titulo={i.titulo} />
                <span className="inline-flex items-center gap-2 text-sm font-medium">
                  <span className="size-2 rounded-full bg-white" aria-hidden="true" />
                  {estilosEstado[i.estado].nombre}
                </span>
                <span className="flex items-center gap-3 text-xs text-trazo">
                  {i.codigo}
                  <Link to={`/inventario/${i.id}/editar`} className="font-medium text-white hover:underline">Editar</Link>
                </span>
              </div>
              <div className="flex grow flex-col p-5">
              <h2 className="ancha text-lg font-semibold leading-snug">{i.titulo}</h2>
              <p className="text-sm text-niebla">{i.barrio}, {i.ciudad}{i.estrato ? `, estrato ${i.estrato}` : ''}</p>
              <p className="mt-0.5 text-sm text-grafito">{i.direccion}</p>

              <p className={`ancha cifra mt-4 text-[26px] font-semibold leading-none ${fueraDeOferta ? 'text-niebla' : 'text-tinta'}`}>
                {formatoPesos(i.operacion === 'VENTA' ? i.precioVenta : i.canonArriendo)}
                {i.operacion === 'ARRIENDO' && <span className="ml-1 text-sm font-normal text-niebla">al mes</span>}
              </p>
              {i.valorAdministracion > 0 && (
                <p className="mt-1.5 text-xs text-niebla">Administración {formatoPesos(i.valorAdministracion)}</p>
              )}

              {extra && (
                <div className="mt-4 space-y-2.5 border-t border-linea pt-3 text-sm">
                  <p className="text-grafito">
                    {extra.dueno ? (
                      <>Dueño: <b className="text-tinta">{extra.dueno.nombre}</b>{extra.dueno.telefono && ` · ${extra.dueno.telefono}`}
                        {extra.dueno.numeroWhatsapp && <> · <a href={`https://wa.me/${extra.dueno.numeroWhatsapp}`} target="_blank" rel="noopener noreferrer" className="font-medium text-cobalto hover:underline">WhatsApp</a></>}
                      </>
                    ) : <Link to={`/inventario/${i.id}/editar`} className="font-medium text-ambar hover:underline">Sin dueño asignado: asígnalo</Link>}
                  </p>
                  <div className="flex flex-wrap items-center gap-1.5">
                    <span className="text-xs font-semibold text-niebla">Publicado en</span>
                    {extra.publicaciones.length === 0 && <span className="rounded-full border border-linea bg-papel px-2.5 py-0.5 text-xs font-semibold text-grafito">Aún sin publicar</span>}
                    {extra.publicaciones.map((a) => (
                      <span key={a.canal} className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        extra.alerta === 'RETIRAR' ? 'bg-red-50 text-sello' : a.precioDesactualizado ? 'bg-ambar-suave text-ambar' : 'bg-emerald-50 text-emerald-800'}`}>
                        {textoCanalPublicacion(a.canal)}{extra.alerta === 'RETIRAR' ? ' · sigue publicado' : a.precioDesactualizado ? ' · precio viejo' : ' ✓'}
                      </span>
                    ))}
                  </div>
                  {extra.alerta === 'RETIRAR' && (
                    <p role="alert" className="rounded-control bg-red-50 px-2.5 py-2 text-sm font-semibold text-sello">
                      Está {estilosEstado[i.estado].nombre.toLowerCase()} y sigue publicado en {extra.publicaciones.length === 1 ? '1 canal' : `${extra.publicaciones.length} canales`}.{' '}
                      <Link to={`/inventario/${i.id}/editar`} className="underline">Retira los anuncios.</Link>
                    </p>
                  )}
                  {extra.alerta === 'PRECIO_VIEJO' && (
                    <p role="alert" className="rounded-control bg-ambar-suave px-2.5 py-2 text-sm font-semibold text-ambar">
                      {extra.publicaciones.filter((a) => a.precioDesactualizado).map((a) => `${textoCanalPublicacion(a.canal)} dice ${formatoPesos(a.precioPublicado)}`).join(' y ')}; hoy vale {formatoPesos(i.operacion === 'VENTA' ? i.precioVenta : i.canonArriendo)}.{' '}
                      <Link to={`/inventario/${i.id}/editar`} className="underline">Corrige el anuncio.</Link>
                    </p>
                  )}
                </div>
              )}

              <div className="min-h-5 grow" aria-hidden="true" />
              <ul className="flex flex-wrap gap-x-5 gap-y-2 border-t border-linea pt-4 text-sm text-grafito">
                <li className="flex items-center gap-1.5"><Icono nombre="cama" className="size-4 text-niebla" />{i.habitaciones} habitaciones</li>
                <li className="flex items-center gap-1.5"><Icono nombre="bano" className="size-4 text-niebla" />{i.banos} baños</li>
                <li className="flex items-center gap-1.5"><Icono nombre="area" className="size-4 text-niebla" />{i.areaM2} m²</li>
                <li className="flex items-center gap-1.5"><Icono nombre="carro" className="size-4 text-niebla" />
                  {i.parqueaderos === 0 ? 'Sin parqueadero' : i.parqueaderos === 1 ? '1 parqueadero' : `${i.parqueaderos} parqueaderos`}
                </li>
              </ul>
              </div>
            </li>
          )
        })}
      </ul>

      {inmuebles && visibles.length === 0 && (
        <p className="mt-6 text-niebla">No hay inmuebles {nombreFiltro(filtro).toLowerCase()} en este momento.</p>
      )}
    </div>
  )
}
