export type Rol = 'ADMIN' | 'ASESOR' | 'PROPIETARIO' | 'COMPRADOR'

export interface PerfilUsuario {
  id: number
  nombre: string
  email: string
  rol: Rol
  inmobiliariaId: number
  inmobiliaria: string
  /** El hash de su foto de perfil; null si no tiene. Cambia cuando sube otra. */
  fotoVersion?: string | null
}

export interface RespuestaLogin {
  token: string
  expiraEn: string
  usuario: PerfilUsuario
}

export interface EstadoSistema {
  iaDisponible: boolean
  modeloChat: string
  modeloEmbeddings: string
  aviso: string | null
}

/** La foto de portada de un inmueble: `version` cambia al subir otra, `focoX/focoY` es la parte que debe quedar visible. */
export interface FotoInmueble {
  version: string
  focoX: number
  focoY: number
  ancho: number
  alto: number
}

export type TipoImagen = 'FOTO' | 'PLANO'

/** Una imagen de la galería de un inmueble: una foto (se recorta) o un plano (se muestra completo). */
export interface ImagenInmueble {
  id: number
  tipo: TipoImagen
  orden: number
  etiqueta: string | null
  version: string
  focoX: number
  focoY: number
  ancho: number
  alto: number
}

export type EstadoInmueble = 'DISPONIBLE' | 'SEPARADO' | 'ARRENDADO' | 'VENDIDO'

export interface Inmueble {
  id: number
  codigo: string
  titulo: string
  tipo: string
  direccion: string
  barrio: string
  ciudad: string
  estrato: number | null
  areaM2: number
  habitaciones: number
  banos: number
  parqueaderos: number
  aceptaMascotas: boolean
  valorAdministracion: number
  operacion: 'VENTA' | 'ARRIENDO'
  precioVenta: number | null
  canonArriendo: number | null
  esVis: boolean
  propiedadHorizontal: boolean
  descripcion: string
  estado: EstadoInmueble
  foto: FotoInmueble | null
}

export type EstadoIndexacion = 'EN_COLA' | 'PROCESANDO' | 'INDEXADO' | 'ERROR'
export type ClasificacionEstado = 'SIN_CLASIFICAR' | 'SUGERIDA' | 'CONFIRMADA'

export interface Documento {
  id: number
  inmuebleId: number
  negocioId: number | null
  nombreArchivo: string
  tamanoBytes: number
  paginas: number | null
  paginasOcr: number
  estadoIndexacion: EstadoIndexacion
  error: string | null
  indexadoEn: string | null
  vectorizado: boolean
  tipoSugerido: string | null
  fechaExpedicionSugerida: string | null
  confianza: number | null
  clasificacionEstado: ClasificacionEstado
  tipoConfirmado: string | null
  fechaExpedicionConfirmada: string | null
  creadoEn: string
}

export interface Cita {
  numero: number
  documentoId: number
  nombreArchivo: string
  paginaInicio: number
  paginaFin: number
  seccion: string | null
}

export interface RespuestaConsulta {
  respuesta: string | null
  citas: Cita[]
  sinEvidencia: boolean
  modoManual: boolean
  /** Algo que afecta la búsqueda, p. ej. fragmentos indexados con otro modelo de embeddings. */
  aviso: string | null
}

export type Intencion = 'COMPRAR' | 'ARRENDAR'

export interface Cliente {
  id: number
  nombre: string
  email: string | null
  telefono: string | null
  ingresoFamiliar: number
  ahorro: number
  deudasMensuales: number
  intencion: Intencion
  habitacionesMin: number
  zonas: string[]
  preferencias: string
  autorizacionDatos: boolean
  autorizacionFecha: string
  /** Solo en la lista y solo para quien quiere comprar: lo calcula el backend con las reglas. */
  topeDeCompra?: number | null
  limitadoPor?: 'AHORRO' | 'CAPACIDAD_DE_PAGO' | null
  fotoVersion?: string | null
  fuente?: FuenteCliente
  estadoSeguimiento?: EstadoSeguimiento
  /** El asesor responsable; null = sin asesor. */
  asesorId?: number | null
  asesorNombre?: string | null
  ultimoContactoEn?: string | null
  proximoContacto?: string | null
}

/** Lo que la IA propone a partir de lo que dijo el cliente: solo una sugerencia que el asesor confirma. */
export interface PerfilSugerido {
  nombre: string | null
  ingresoFamiliar: number | null
  ahorro: number | null
  deudasMensuales: number | null
  intencion: Intencion | null
  habitacionesMin: number | null
  zonas: string[]
  preferencias: string | null
  email: string | null
  telefono: string | null
}

export type TipoTasa = 'VIS' | 'NO_VIS'

export interface Tasa {
  id: number
  banco: string
  tipo: TipoTasa
  tasaEa: number
  vigenteDesde: string
  fuente: string
  fechaCarga: string
  esEjemplo: boolean
}

export interface PresupuestoCalculado {
  cuotaMaxima: number
  montoQueSoportaLaCuota: number
  topePorAhorro: number
  topePorCapacidadDePago: number
  topeDeCompra: number
  limitante: 'AHORRO' | 'CAPACIDAD_DE_PAGO'
  cuotaInicialMinimaDelTope: number
  endeudamientoConCuotaMaxima: number | null
  alertaEndeudamiento: boolean
}

export interface PresupuestoCliente {
  clienteId: number
  nombre: string
  plazoAnios: number
  vis: boolean
  pctCuotaMaximaIngreso: number
  pctCuotaInicial: number
  tasa: Tasa
  ingresoFamiliar: number
  ahorro: number
  deudasMensuales: number
  presupuesto: PresupuestoCalculado
  avisos: string[]
}

export interface ResultadoInmueble {
  inmueble: Inmueble
  coincidenciaPct: number | null
}

export interface RespuestaBusqueda {
  resultados: ResultadoInmueble[]
  ordenadoPorSimilitud: boolean
  aviso: string | null
}

export interface Simulacion {
  montoFinanciado: number
  plazoAnios: number
  numeroCuotas: number
  cuotaMensual: number
  totalAPagar: number
  totalIntereses: number
  tasaMensual: number
  tasa: Tasa
  cuotaMaxima: number | null
  porcentajeSobreIngreso: number | null
  cumpleCuotaMaxima: boolean | null
  precioInmueble: number | null
  cuotaInicial: number | null
  cuotaInicialMinima: number | null
  cumpleCuotaInicial: boolean | null
  aviso: string
}

export type EstadoRequisito = 'PENDIENTE' | 'SUGERIDO' | 'RECIBIDO' | 'POR_VENCER' | 'VENCIDO' | 'NO_APLICA'
export type HipotecaVigente = 'SI' | 'NO' | 'DESCONOCIDO'
export type EstadoCivil = 'SOLTERO' | 'CASADO' | 'UNION_MARITAL' | 'DIVORCIADO' | 'VIUDO'
export type TipoPersona = 'NATURAL' | 'JURIDICA'

export interface Propietario {
  id: number
  tipoPersona: TipoPersona
  nombre: string
  tipoDocumento: string
  numeroDocumento: string
  email: string | null
  telefono: string | null
  estadoCivil: EstadoCivil | null
  autorizacionDatos: boolean
  autorizacionFecha: string
  fotoVersion?: string | null
}

export interface Negocio {
  id: number
  inmuebleId: number
  inmuebleTitulo: string
  propietarioId: number
  propietarioNombre: string
  clienteCompradorId: number | null
  clienteCompradorNombre: string | null
  asesorId: number
  asesorNombre: string | null
  fechaFirmaTentativa: string | null
  actuaPorApoderado: boolean
  hipotecaVigente: HipotecaVigente
  estado: 'ABIERTO' | 'FIRMADO' | 'CANCELADO'
  listoParaFirmar: boolean
  semaforo: string
  faltan: number
  porcentajeAvance: number
  propietarioFotoVersion?: string | null
  clienteCompradorFotoVersion?: string | null
  asesorFotoVersion?: string | null
  /** El cierre (venta firmada): cuándo y por cuánto. Solo si el negocio está FIRMADO. */
  firmadoEn?: string | null
  valorCierre?: number | null
  notaCierre?: string | null
  /** El precio publicado del inmueble: con él se propone el valor del cierre. */
  precioPublicado?: number | null
  /** Si quien mira puede cerrarlo ahora (está abierto y es su asesor o un administrador). */
  puedeCerrar: boolean
  /** «Eliminado»: oculto de las listas pero conservado; solo el administrador lo ve (y lo recupera). */
  eliminado: boolean
  /** Si quien mira puede eliminarlo ahora (está cerrado o cancelado y todavía visible). */
  puedeEliminar: boolean
}

export interface ItemDocumental {
  id: number
  requisitoId: number
  codigo: string
  nombre: string
  descripcion: string
  obligatorio: boolean
  estado: EstadoRequisito
  detalle: string
  venceEl: string | null
  estadoRegistrado: 'PENDIENTE' | 'SUGERIDO' | 'RECIBIDO' | 'NO_APLICA_MANUAL'
  /** Quién dejó la sugerencia: la IA o el propietario desde su portal. */
  sugeridoPor: 'IA' | 'PROPIETARIO' | null
  fechaExpedicion: string | null
  documentoId: number | null
  documentoNombre: string | null
  recibidoPor: string | null
  recibidoEn: string | null
  nota: string | null
  requiereFecha: boolean
}

export interface EstadoDocumental {
  negocioId: number
  listoParaFirmar: boolean
  semaforo: string
  faltan: number
  obligatoriosQueAplican: number
  recibidos: number
  porcentajeAvance: number
  items: ItemDocumental[]
  advertencias: string[]
  aviso: string
}

export type EstadoRecordatorio = 'SUGERIDO' | 'APROBADO' | 'ENVIADO' | 'DESCARTADO' | 'ERROR_ENVIO'

export interface Recordatorio {
  id: number
  negocioId: number
  inmuebleTitulo: string | null
  propietarioNombre: string | null
  destinatarioEmail: string | null
  estado: EstadoRecordatorio
  items: { codigo: string; nombre: string; estado: string; detalle: string; venceEl: string | null }[]
  asunto: string
  cuerpo: string
  cuerpoSugerido: string
  origenTexto: 'IA' | 'PLANTILLA'
  creadoEn: string
  editadoPor: string | null
  aprobadoPor: string | null
  aprobadoEn: string | null
  enviadoEn: string | null
  error: string | null
  advertencias: string[]
  canal: 'CORREO' | 'WHATSAPP'
  /** El celular del propietario en formato internacional (573101234567); null si no tiene uno válido. */
  numeroWhatsapp: string | null
}

export interface Requisito {
  id: number
  codigo: string
  nombre: string
  descripcion: string
  orden: number
  activo: boolean
  reglaAplica: string
  obligatorio: boolean
  reglaVigencia: 'NINGUNA' | 'DIAS_DESDE_EXPEDICION' | 'ANIO_EN_CURSO' | 'MES_EN_CURSO'
  vigenciaDias: number | null
  aviso: string
}

export interface ResumenDiario {
  fecha: string
  negociosAbiertos: number
  bloqueados: {
    negocioId: number
    inmueble: string
    propietario: string
    fechaFirma: string | null
    semaforo: string
    faltan: number
    vencidos: number
    porVencer: number
    pendientes: string[]
  }[]
  vencenEstaSemana: { negocioId: number; inmueble: string; documento: string; venceEl: string; diasRestantes: number }[]
  recordatoriosPorAprobar: number
  solicitudesPorAtender: number
}

export interface CitaAsistente {
  numero: number
  documentoId: number
  nombreArchivo: string
  paginaInicio: number
  paginaFin: number
  seccion: string | null
}

export interface RespuestaAsistente {
  conversacionId: string
  respuesta: string
  herramientas: string[]
  citas: CitaAsistente[]
  recordatoriosCreados: number[]
  cifrasSinRespaldo: string[]
  aviso: string | null
}

export type ModoReduccion = 'REDUCIR_PLAZO' | 'REDUCIR_CUOTA'
export type FrecuenciaAbono = 'MENSUAL' | 'ANUAL' | 'UNICO'

export interface FilaAmortizacion {
  mes: number
  cuota: number
  intereses: number
  capital: number
  abono: number
  saldo: number
  interesesAcumulados: number
}

/** El escenario «actual» (sin abono) trae null en los campos de ahorro; todo viene calculado del backend. */
export interface EscenarioReduccion {
  abono: number | null
  cuotaInicial: number
  cuotaFinal: number
  cuotas: number
  totalIntereses: number
  totalAbonos: number
  totalPagado: number
  totalSeguro: number
  desembolsoMensual: number
  ahorroIntereses: number | null
  ahorroSeguro: number | null
  ahorroTotal: number | null
  cuotasReducidas: number | null
  ingresoRequerido: number | null
  cumpleIngreso: boolean | null
}

export interface SimulacionReduccion {
  clienteId: number | null
  clienteNombre: string | null
  banco: string | null
  saldo: number
  tasaEa: number
  cuotasPendientes: number
  seguroMensual: number
  modo: ModoReduccion
  frecuencia: FrecuenciaAbono
  pctCuotaMaxIngreso: number
  /** Cómo se reparte la primera cuota del crédito actual (la misma en todos los escenarios). */
  primeraCuotaCapital: number
  primeraCuotaIntereses: number
  actual: EscenarioReduccion
  escenarios: EscenarioReduccion[]
  escenarioDeLaTabla: number
  tabla: FilaAmortizacion[]
  aviso: string
}

// ---------------------------------------------------------------- usuarios, invitaciones y portal del propietario

export type EstadoAcceso = 'SIN_INVITAR' | 'INVITADO' | 'ACTIVO' | 'DESACTIVADO'

export interface UsuarioPersonal {
  id: number
  nombre: string
  email: string
  rol: Rol
  estado: EstadoAcceso
  ultimoIngreso: string | null
  invitacionVence: string | null
  esUstedMismo: boolean
}

/** `enlace` es personal y vence en 72 horas: sirve para compartirlo por otro medio si el correo no llega. */
export interface UsuarioInvitado {
  usuario: UsuarioPersonal
  correoEnviado: boolean
  enlace: string
}

export interface AccesoPortal {
  estado: EstadoAcceso
  email: string | null
  invitadoEn: string | null
  invitacionVence: string | null
  ultimoIngreso: string | null
}

export interface InvitacionPortal {
  acceso: AccesoPortal
  correoEnviado: boolean
  enlace: string
}

export interface CorreoVistaPrevia {
  para: string
  asunto: string
  cuerpo: string
}

export interface VistaInvitacion {
  nombre: string
  inmobiliaria: string
  rol: Rol
  yaTieneCuenta: boolean
}

export interface NegocioPortal {
  id: number
  inmuebleId: number
  inmueble: string
  barrio: string
  ciudad: string
  estado: 'ABIERTO' | 'FIRMADO' | 'CANCELADO'
  listoParaFirmar: boolean
  semaforo: string
  faltan: number
  porcentajeAvance: number
  fechaFirma: string | null
  asesorNombre: string | null
  asesorEmail: string | null
  foto: FotoInmueble | null
}

export interface DocumentoPortal {
  id: number
  nombre: string
  descripcion: string
  obligatorio: boolean
  estado: EstadoRequisito
  detalle: string
  venceEl: string | null
  enviadoPorUsted: boolean
  documentoNombre: string | null
  puedeEnviar: boolean
}

export interface DetallePortal {
  negocio: NegocioPortal
  documentos: DocumentoPortal[]
  aviso: string
}

export interface RecordatorioPortal {
  asunto: string
  cuerpo: string
  enviadoEn: string
}

// ---- Portal del comprador (Fase 9) ----

export type InteresComprador = 'ME_INTERESA' | 'NO_ME_INTERESA'

export interface PresupuestoComprador {
  topeDeCompra: number
  limitante: 'AHORRO' | 'CAPACIDAD_DE_PAGO'
  ahorro: number
  pctCuotaInicial: number
  cuotaMaxima: number
  pctCuotaMaxima: number
  plazoAnios: number
  tasa: Tasa
  avisos: string[]
}

export interface PerfilComprador {
  nombre: string
  asesor: { nombre: string; email: string } | null
  presupuesto: PresupuestoComprador | null
}

export interface InmuebleResumenComprador {
  id: number
  titulo: string
  barrio: string
  ciudad: string
  precio: number
  areaM2: number
  habitaciones: number
  banos: number
  parqueaderos: number
  disponible: boolean
  nota: string | null
  interes: InteresComprador | null
  foto: FotoInmueble | null
  /** Cuánto pasa el precio de su tope de compra (calculado en el servidor); null si no lo pasa. */
  excedenteSobreTope: number | null
}

export interface ControlesSimulador {
  cuotaInicialMinima: number
  cuotaInicialMaxima: number
  ahorroAlcanza: boolean
  faltanteCuotaInicial: number
  plazoPorDefecto: number
  plazoMinimo: number
  plazoMaximo: number
}

export interface FichaComprador {
  id: number
  titulo: string
  tipo: string
  barrio: string
  ciudad: string
  estrato: number | null
  areaM2: number
  habitaciones: number
  banos: number
  parqueaderos: number
  aceptaMascotas: boolean
  propiedadHorizontal: boolean
  esVis: boolean
  valorAdministracion: number
  precio: number
  descripcion: string
  disponible: boolean
  nota: string | null
  interes: InteresComprador | null
  foto: FotoInmueble | null
  imagenes: ImagenInmueble[]
  simulador: ControlesSimulador | null
  excedenteSobreTope: number | null
}

export interface SimulacionCompra {
  precio: number
  cuotaInicial: number
  cuotaInicialMinima: number
  cuotaInicialMaxima: number
  ahorroAlcanza: boolean
  faltanteCuotaInicial: number
  montoFinanciado: number
  plazoAnios: number
  numeroCuotas: number
  cuotaMensual: number
  totalAPagar: number
  totalIntereses: number
  cuotaMaxima: number
  porcentajeSobreIngreso: number | null
  cumpleCuotaMaxima: boolean
  excesoMensual: number
  veredicto: string
  tasa: Tasa
  aviso: string
}

export interface SolicitudDelComprador {
  id: number
  inmuebleId: number | null
  inmuebleTitulo: string | null
  mensaje: string
  creadaEn: string
  atendida: boolean
}

export interface CompartidoConCliente {
  inmuebleId: number
  titulo: string
  barrio: string
  ciudad: string
  precio: number
  estado: EstadoInmueble
  nota: string | null
  compartidoEn: string
  interes: InteresComprador | null
  interesEn: string | null
}

export interface SolicitudPendiente {
  id: number
  clienteId: number
  clienteNombre: string
  inmuebleId: number | null
  inmuebleTitulo: string | null
  mensaje: string
  creadaEn: string
}

// ---------------------------------------------------------------- rendimiento y equipo

export type Periodo = 'MES' | 'ANIO' | 'TODO'

export interface Rendimiento {
  usuarioId: number
  nombre: string
  rol: Rol
  fotoVersion: string | null
  vendidos: number
  valorVendido: number
  abiertos: number
  cancelados: number
  diasPromedioCierre: number | null
  tasaDeCierre: number | null
}

export interface CierreReciente {
  negocioId: number
  inmueble: string
  valor: number
  firmadoEn: string
}

export interface RendimientoPersonal {
  periodo: Periodo
  rendimiento: Rendimiento
  ultimosCierres: CierreReciente[]
}

export interface RendimientoEquipo {
  periodo: Periodo
  asesores: Rendimiento[]
  totales: { vendidos: number; valorVendido: number; asesores: number }
}


// ---------- Seguimiento de clientes ----------

export type FuenteCliente = 'MARKETPLACE' | 'TIKTOK' | 'INSTAGRAM' | 'REFERIDO' | 'OTRO'
export type EstadoSeguimiento = 'NUEVO' | 'CONVERSANDO' | 'VISITA_HECHA' | 'CON_OFERTA' | 'COMPRADO' | 'DESCARTADO'
export type MotivoSeguimiento = 'SIN_PRIMER_MENSAJE' | 'SIN_CONTACTO' | 'VISITA_SIN_RESPUESTA' | 'OFERTA_SIN_MOVIMIENTO'
export type CanalContacto = 'WHATSAPP' | 'LLAMADA' | 'VISITA' | 'OTRO'

export interface ItemBandeja {
  clienteId: number
  nombre: string
  fotoVersion: string | null
  intencion: Intencion
  fuente: FuenteCliente
  estado: EstadoSeguimiento
  motivo: MotivoSeguimiento
  diasSinContacto: number
  /** Compra: lo que le alcanza. Arriendo: el canon máximo. Null si no se pudo calcular. */
  tope: number | null
  zonas: string[]
  habitacionesMin: number
  tieneWhatsapp: boolean
  asesorId: number | null
  asesorNombre: string | null
}

export interface Bandeja {
  fecha: string
  diasSinContacto: number
  resumen: Partial<Record<EstadoSeguimiento, number>>
  pendientes: ItemBandeja[]
}

export interface SugerenciaInmueble {
  inmueble: Inmueble
  razones: string[]
}

export interface BorradorMensaje {
  clienteId: number
  texto: string
  origen: 'IA' | 'PLANTILLA'
  sugerido: boolean
  inmuebles: SugerenciaInmueble[]
  numeroWhatsapp: string | null
  enlaceWhatsapp: string | null
  aviso: string | null
}

export interface ContactoCliente {
  id: number
  canal: CanalContacto
  nota: string
  creadoEn: string
  asesor: string
  inmueblesOfrecidos: { id: number; codigo: string; titulo: string }[]
}

export interface SeguimientoCliente {
  clienteId: number
  fuente: FuenteCliente
  estado: EstadoSeguimiento
  ultimoContacto: string | null
  proximoContacto: string | null
  motivoDescarte: string | null
  pendienteHoy: { motivo: MotivoSeguimiento; diasSinContacto: number; urgencia: number } | null
  contactos: ContactoCliente[]
}


// ---------- Firmas próximas ----------

export type GrupoFirma = 'FECHA_VENCIDA' | 'ESTA_SEMANA' | 'MAS_ADELANTE' | 'SIN_FECHA'

export interface FirmaProxima {
  negocioId: number
  inmueble: string
  propietario: string
  fechaFirma: string | null
  /** Negativo si la fecha ya pasó; null si no hay fecha. */
  diasRestantes: number | null
  grupo: GrupoFirma
  listoParaFirmar: boolean
  semaforo: string
  faltan: number
  vencidos: number
  porVencer: number
  pendientes: { nombre: string; estado: string }[]
  propietarioConWhatsapp: boolean
  tieneRecordatorioPorAprobar: boolean
}

export interface FirmasProximas {
  fecha: string
  negociosAbiertos: number
  requierenAtencion: number
  listosParaFirmar: number
  sinFecha: number
  firmas: FirmaProxima[]
}

// ---------- Dueño y anuncios del inmueble ----------

export type CanalPublicacion = 'MARKETPLACE' | 'TIKTOK' | 'INSTAGRAM' | 'OTRO'
export type AlertaAnuncio = 'RETIRAR' | 'PRECIO_VIEJO'

export interface Publicacion {
  canal: CanalPublicacion
  enlace: string | null
  /** El precio que dice el anuncio. */
  precioPublicado: number
  publicadoEn: string
  /** El anuncio muestra un precio distinto al actual del inmueble. */
  precioDesactualizado: boolean
}

export interface DuenoInmueble {
  id: number
  nombre: string
  telefono: string | null
  /** El celular en formato internacional (573101234567); null si no es un celular válido. */
  numeroWhatsapp: string | null
}

export interface ExtraInmueble {
  dueno: DuenoInmueble | null
  publicaciones: Publicacion[]
  alerta: AlertaAnuncio | null
}

export interface ExtrasInventario {
  porInmueble: Record<string, ExtraInmueble>
  resumen: { paraRetirar: number; precioViejo: number }
}

// ---------- Importación del inventario ----------

export interface FilaImportacion {
  /** El número de fila de la hoja (la 1 es el encabezado). */
  numero: number
  codigo: string
  titulo: string
  errores: string[]
}

export interface ReporteImportacion {
  totalFilas: number
  validas: number
  conErrores: number
  importado: boolean
  creados: number
  filas: FilaImportacion[]
}

// ---------- Marca de la inmobiliaria ----------

export type TipoLetra = 'MODERNA' | 'CLASICA' | 'REDONDEADA'

export interface PaletaMarca {
  marca: string
  oscuro: string
  accion: string
  accionHondo: string
  suave: string
  papel: string
  trazo: string
}

export interface Marca {
  /** false: la inmobiliaria no ha configurado su marca y se conserva el diseño de Predia. */
  configurada: boolean
  nombreComercial: string | null
  subtitulo: string | null
  colorPrincipal: string | null
  tipoLetra: TipoLetra
  whatsapp: string | null
  numeroWhatsapp: string | null
  instagram: string | null
  tiktok: string | null
  facebook: string | null
  correo: string | null
  sitioWeb: string | null
  servicios: string[]
  dominio: string | null
  paleta: PaletaMarca | null
  avisos: string[]
  /** El logo como «data:image/png;base64,…». */
  logo: string | null
  /** Con fondo transparente se puede mostrar en blanco sobre una franja de color. */
  logoTransparente: boolean
  logoVersion: string | null
  /** Versión del ícono de la pestaña y de la pantalla de inicio; null si no subió uno. */
  iconoVersion: string | null
}

// ---------- Ajustes de la inmobiliaria ----------

export interface Ajustes {
  /** Fracciones: 0,30 = 30 %. */
  pctCuotaMaxIngreso: number
  pctCuotaInicial: number
  pctCuotaInicialVis: number
  plazoDefaultAnios: number
  diasAlertaVencimiento: number
  ciudadesConValorizacion: string[]
  umbralSimilitudRag: number
  emailRemitente: string | null
  diasSinContacto: number
  diasConOferta: number
  /** true: cada asesor ve solo sus clientes (el administrador ve todos). false: todos ven todos. */
  clientesPorAsesor: boolean
}
