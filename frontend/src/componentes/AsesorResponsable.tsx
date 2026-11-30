import { useEffect, useState } from 'react'
import { api, ErrorApi } from '../api/cliente'
import type { Cliente, UsuarioPersonal } from '../api/tipos'
import { useSesion } from '../sesion/Sesion'
import { Aviso, claseBotonSecundario, claseInput } from './Formulario'

/**
 * El asesor responsable de un cliente. Todos ven quién es; solo el administrador puede cambiarlo (por ejemplo, si alguien se
 * va o hay que repartir mejor la carga). El historial y los negocios abiertos no se tocan: cambia quién lo atiende de aquí en adelante.
 */
export function AsesorResponsable({ cliente, onCambio }: { cliente: Cliente; onCambio: (c: Cliente) => void }) {
  const { usuario } = useSesion()
  const esAdmin = usuario?.rol === 'ADMIN'
  const [personal, setPersonal] = useState<UsuarioPersonal[]>([])
  const [eleccion, setEleccion] = useState<number | ''>(cliente.asesorId ?? '')
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!esAdmin) return
    api<UsuarioPersonal[]>('/usuarios').then((u) => setPersonal(u.filter((x) => x.estado === 'ACTIVO'))).catch(() => setPersonal([]))
  }, [esAdmin])
  useEffect(() => { setEleccion(cliente.asesorId ?? '') }, [cliente.asesorId])

  const cambiar = async () => {
    setGuardando(true); setError(null)
    try {
      onCambio(await api<Cliente>(`/clientes/${cliente.id}/asesor`, { method: 'PUT', body: JSON.stringify({ asesorId: eleccion === '' ? null : eleccion }) }))
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : 'No se pudo cambiar el asesor.')
    } finally { setGuardando(false) }
  }

  return (
    <div className="mt-4 rounded-panel border border-linea bg-white p-4">
      <div className="text-sm">
        <span className="text-niebla">Asesor responsable: </span>
        {cliente.asesorNombre ? <b className="text-tinta">{cliente.asesorNombre}</b> : <b className="text-ambar">Sin asesor</b>}
      </div>
      {esAdmin && (
        <div className="mt-3 flex flex-wrap items-end gap-3">
          <div className="min-w-[14rem] flex-1">
            <label htmlFor="asesor-cliente" className="mb-1.5 block text-sm font-medium text-tinta">Cambiar de asesor</label>
            <select id="asesor-cliente" value={eleccion} onChange={(e) => setEleccion(e.target.value === '' ? '' : Number(e.target.value))} className={claseInput}>
              <option value="">Sin asesor</option>
              {personal.map((p) => <option key={p.id} value={p.id}>{p.nombre}{p.rol === 'ADMIN' ? ' (administrador)' : ''}</option>)}
            </select>
          </div>
          <button type="button" disabled={guardando || eleccion === (cliente.asesorId ?? '')} onClick={() => void cambiar()} className={claseBotonSecundario}>Guardar asesor</button>
        </div>
      )}
      {error && <div className="mt-3"><Aviso tipo="error">{error}</Aviso></div>}
    </div>
  )
}
