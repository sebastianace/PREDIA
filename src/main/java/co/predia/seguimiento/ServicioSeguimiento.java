package co.predia.seguimiento;

import co.predia.cierre.recordatorios.OrigenTexto;
import co.predia.clientes.AccesoClientes;
import co.predia.clientes.Cliente;
import co.predia.clientes.ClienteRepository;
import co.predia.clientes.EstadoSeguimiento;
import co.predia.clientes.FuenteCliente;
import co.predia.clientes.Intencion;
import co.predia.clientes.PresupuestoService;
import co.predia.comun.seguridad.UsuarioActual;
import co.predia.comun.web.RecursoNoEncontradoException;
import co.predia.comun.web.ReglaNegocioException;
import co.predia.inmobiliaria.InmobiliariaRepository;
import co.predia.inmobiliaria.ParametrosInmobiliaria;
import co.predia.inmobiliaria.ParametrosInmobiliariaRepository;
import co.predia.inmobiliaria.Usuario;
import co.predia.inmobiliaria.UsuarioRepository;
import co.predia.inventario.EstadoInmueble;
import co.predia.inventario.Inmueble;
import co.predia.inventario.InmuebleDto;
import co.predia.inventario.InmuebleRepository;
import co.predia.inventario.Operacion;
import co.predia.perfil.FotoPerfilRepositorio;
import co.predia.perfil.SujetoFoto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Seguimiento de clientes: la bandeja «A quién escribir hoy», el borrador de mensaje, el registro de contactos y el
 * estado de cada cliente. Las reglas están en Java ({@link ReglasSeguimiento}, {@link SugeridorInmuebles}); la IA solo
 * redacta, y el asesor decide qué se envía. Predia nunca escribe a un cliente por su cuenta.
 */
@Service
public class ServicioSeguimiento {

    private final ClienteRepository clientes;
    private final ContactoClienteRepository contactos;
    private final InmuebleRepository inmuebles;
    private final ParametrosInmobiliariaRepository parametros;
    private final PresupuestoService presupuestos;
    private final RedactorSeguimiento redactor;
    private final UsuarioRepository usuarios;
    private final FotoPerfilRepositorio fotos;
    private final InmobiliariaRepository inmobiliarias;
    private final Clock reloj;
    private final AccesoClientes acceso;

    public ServicioSeguimiento(ClienteRepository clientes, ContactoClienteRepository contactos,
                               InmuebleRepository inmuebles, ParametrosInmobiliariaRepository parametros,
                               PresupuestoService presupuestos, RedactorSeguimiento redactor, UsuarioRepository usuarios,
                               FotoPerfilRepositorio fotos, InmobiliariaRepository inmobiliarias, Clock reloj,
                               AccesoClientes acceso) {
        this.acceso = acceso;
        this.clientes = clientes;
        this.contactos = contactos;
        this.inmuebles = inmuebles;
        this.parametros = parametros;
        this.presupuestos = presupuestos;
        this.redactor = redactor;
        this.usuarios = usuarios;
        this.fotos = fotos;
        this.inmobiliarias = inmobiliarias;
        this.reloj = reloj;
    }

    // ---------- Respuestas ----------

    public record ItemBandeja(Long clienteId, String nombre, String fotoVersion, Intencion intencion,
                              FuenteCliente fuente, EstadoSeguimiento estado, ReglasSeguimiento.Motivo motivo,
                              long diasSinContacto, BigDecimal tope, List<String> zonas, short habitacionesMin,
                              boolean tieneWhatsapp, Long asesorId, String asesorNombre) {
    }

    public record Bandeja(LocalDate fecha, int diasSinContacto, Map<EstadoSeguimiento, Long> resumen,
                          List<ItemBandeja> pendientes) {
    }

    public record SugerenciaDto(InmuebleDto inmueble, List<String> razones) {
    }

    public record BorradorDto(Long clienteId, String texto, OrigenTexto origen, boolean sugerido,
                              List<SugerenciaDto> inmuebles, String numeroWhatsapp, String enlaceWhatsapp, String aviso) {
    }

    public record InmuebleOfrecido(Long id, String codigo, String titulo) {
    }

    public record ContactoDto(Long id, CanalContacto canal, String nota, Instant creadoEn, String asesor,
                              List<InmuebleOfrecido> inmueblesOfrecidos) {
    }

    public record Seguimiento(Long clienteId, FuenteCliente fuente, EstadoSeguimiento estado, Instant ultimoContacto,
                              LocalDate proximoContacto, String motivoDescarte, ReglasSeguimiento.Pendiente pendienteHoy,
                              List<ContactoDto> contactos) {
    }

    public record SolicitudContacto(CanalContacto canal, String nota, List<Long> inmueblesOfrecidos,
                                    LocalDate proximoContacto, EstadoSeguimiento estado, String motivoDescarte) {
    }

    public record SolicitudSeguimiento(EstadoSeguimiento estado, FuenteCliente fuente, String motivoDescarte,
                                       LocalDate proximoContacto) {
    }

    // ---------- Bandeja ----------

    @Transactional(readOnly = true)
    public Bandeja bandeja(UsuarioActual usuario) {
        Long inmobiliariaId = usuario.inmobiliariaId();
        LocalDate hoy = LocalDate.now(reloj);
        ParametrosInmobiliaria params = params(inmobiliariaId);
        Map<Long, String> fotoDe = fotos.versiones(inmobiliariaId, SujetoFoto.CLIENTE);
        List<Object[]> filas = new ArrayList<>();
        List<Cliente> visibles = acceso.listar(usuario);
        Map<Long, String> asesores = nombresDeAsesores(inmobiliariaId, visibles);
        for (Cliente c : visibles) {
            ReglasSeguimiento.evaluar(c.getEstadoSeguimiento(), c.getUltimoContactoEn(), c.getCreadoEn(),
                    c.getProximoContacto(), hoy, params.getDiasSinContacto(), params.getDiasConOferta(), reloj.getZone())
                    .ifPresent(p -> filas.add(new Object[]{c, p}));
        }
        filas.sort((a, b) -> Integer.compare(((ReglasSeguimiento.Pendiente) b[1]).urgencia(),
                ((ReglasSeguimiento.Pendiente) a[1]).urgencia()));

        Map<EstadoSeguimiento, Long> resumen = new EnumMap<>(EstadoSeguimiento.class);
        List<ItemBandeja> items = new ArrayList<>();
        for (Object[] fila : filas) {
            Cliente c = (Cliente) fila[0];
            ReglasSeguimiento.Pendiente p = (ReglasSeguimiento.Pendiente) fila[1];
            resumen.merge(c.getEstadoSeguimiento(), 1L, Long::sum);
            items.add(new ItemBandeja(c.getId(), c.getNombre(), fotoDe.get(c.getId()), c.getIntencion(), c.getFuente(),
                    c.getEstadoSeguimiento(), p.motivo(), p.diasSinContacto(), tope(inmobiliariaId, c, params),
                    List.copyOf(c.getZonas()), c.getHabitacionesMin(),
                    EnlaceWhatsapp.normalizar(c.getTelefono()) != null, c.getAsesorId(), asesores.get(c.getAsesorId())));
        }
        return new Bandeja(hoy, params.getDiasSinContacto(), resumen, items);
    }

    // ---------- Borrador ----------

    @Transactional(readOnly = true)
    public BorradorDto borrador(UsuarioActual usuario, Long clienteId) {
        Cliente cliente = acceso.obtener(usuario, clienteId);
        ParametrosInmobiliaria params = params(usuario.inmobiliariaId());
        BigDecimal tope = tope(usuario.inmobiliariaId(), cliente, params);

        List<ContactoCliente> historial = contactos
                .findByInmobiliariaIdAndClienteIdOrderByCreadoEnDescIdDesc(usuario.inmobiliariaId(), clienteId);
        Set<Long> yaOfrecidos = new HashSet<>();
        historial.forEach(h -> yaOfrecidos.addAll(h.getInmueblesOfrecidos()));
        String ultimaNota = historial.stream().map(ContactoCliente::getNota).filter(n -> !n.isBlank()).findFirst()
                .orElse(null);

        Operacion operacion = cliente.getIntencion() == Intencion.COMPRAR ? Operacion.VENTA : Operacion.ARRIENDO;
        var sugerencias = SugeridorInmuebles.elegir(
                inmuebles.findByInmobiliariaIdAndEstadoOrderByTituloAsc(usuario.inmobiliariaId(),
                        EstadoInmueble.DISPONIBLE),
                new SugeridorInmuebles.Criterios(operacion, tope, cliente.getHabitacionesMin(), cliente.getZonas(),
                        yaOfrecidos));

        String aviso = null;
        if (tope == null) {
            aviso = "No hay una tasa vigente para calcular lo que le alcanza, así que no se sugirieron inmuebles.";
        } else if (sugerencias.isEmpty()) {
            aviso = "Ningún inmueble disponible encaja ahora con lo que busca (o ya se los ofreciste todos).";
        }
        var borrador = redactor.redactar(new RedactorSeguimiento.Entrada(primerNombre(cliente.getNombre()),
                usuario.nombre(), nombreInmobiliaria(usuario), ultimaNota, sugerencias));
        return new BorradorDto(clienteId, borrador.texto(), borrador.origen(), true,
                sugerencias.stream().map(s -> new SugerenciaDto(InmuebleDto.desde(s.inmueble()), s.razones())).toList(),
                EnlaceWhatsapp.normalizar(cliente.getTelefono()),
                EnlaceWhatsapp.construir(cliente.getTelefono(), borrador.texto()), aviso);
    }

    // ---------- Contactos y estado ----------

    @Transactional
    public Seguimiento registrarContacto(UsuarioActual usuario, Long clienteId, SolicitudContacto s) {
        Cliente cliente = acceso.obtener(usuario, clienteId);
        LocalDate hoy = LocalDate.now(reloj);
        if (s.proximoContacto() != null && s.proximoContacto().isBefore(hoy)) {
            throw new ReglaNegocioException("El próximo contacto no puede ser una fecha pasada.");
        }
        List<Long> ofrecidos = new ArrayList<>(new LinkedHashSet<>(
                s.inmueblesOfrecidos() == null ? List.of() : s.inmueblesOfrecidos()));
        for (Long id : ofrecidos) {
            inmuebles.findByIdAndInmobiliariaId(id, usuario.inmobiliariaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Inmueble", id));
        }
        Instant ahora = reloj.instant();
        contactos.save(new ContactoCliente(usuario.inmobiliariaId(), clienteId, usuario.id(), s.canal(), s.nota(),
                ofrecidos, ahora));
        cliente.registrarContacto(ahora, s.proximoContacto());
        if (s.estado() != null) {
            aplicarEstado(cliente, s.estado(), s.motivoDescarte());
        }
        clientes.save(cliente);
        return detalle(usuario, clienteId);
    }

    @Transactional
    public Seguimiento actualizar(UsuarioActual usuario, Long clienteId, SolicitudSeguimiento s) {
        Cliente cliente = acceso.obtener(usuario, clienteId);
        if (s.fuente() != null) {
            cliente.cambiarFuente(s.fuente());
        }
        if (s.estado() != null) {
            aplicarEstado(cliente, s.estado(), s.motivoDescarte());
        }
        if (s.proximoContacto() != null) {
            if (s.proximoContacto().isBefore(LocalDate.now(reloj))) {
                throw new ReglaNegocioException("El próximo contacto no puede ser una fecha pasada.");
            }
            cliente.programarProximoContacto(s.proximoContacto());
        }
        clientes.save(cliente);
        return detalle(usuario, clienteId);
    }

    /** «Posponer»: el cliente sale de la bandeja y vuelve a aparecer dentro de los días indicados. */
    @Transactional
    public Seguimiento posponer(UsuarioActual usuario, Long clienteId, int dias) {
        Cliente cliente = acceso.obtener(usuario, clienteId);
        if (cliente.getEstadoSeguimiento().estaCerrado()) {
            throw new ReglaNegocioException("Este cliente ya está cerrado: no hay nada que posponer.");
        }
        cliente.programarProximoContacto(LocalDate.now(reloj).plusDays(dias));
        clientes.save(cliente);
        return detalle(usuario, clienteId);
    }

    @Transactional(readOnly = true)
    public Seguimiento detalle(UsuarioActual usuario, Long clienteId) {
        Long inmobiliariaId = usuario.inmobiliariaId();
        Cliente c = acceso.obtener(usuario, clienteId);
        ParametrosInmobiliaria params = params(inmobiliariaId);
        List<ContactoCliente> historial = contactos
                .findByInmobiliariaIdAndClienteIdOrderByCreadoEnDescIdDesc(inmobiliariaId, clienteId);

        Map<Long, String> asesores = usuarios.findAllById(historial.stream().map(ContactoCliente::getUsuarioId)
                .collect(Collectors.toSet())).stream().collect(Collectors.toMap(Usuario::getId, Usuario::getNombre));
        Set<Long> idsInmuebles = historial.stream().flatMap(h -> h.getInmueblesOfrecidos().stream())
                .collect(Collectors.toSet());
        Map<Long, Inmueble> porId = inmuebles.findAllById(idsInmuebles).stream()
                .filter(i -> i.getInmobiliariaId().equals(inmobiliariaId))
                .collect(Collectors.toMap(Inmueble::getId, Function.identity()));

        List<ContactoDto> dtos = historial.stream().map(h -> new ContactoDto(h.getId(), h.getCanal(), h.getNota(),
                h.getCreadoEn(), asesores.getOrDefault(h.getUsuarioId(), "—"),
                h.getInmueblesOfrecidos().stream().map(porId::get).filter(i -> i != null)
                        .map(i -> new InmuebleOfrecido(i.getId(), i.getCodigo(), i.getTitulo())).toList())).toList();

        ZoneId zona = reloj.getZone();
        LocalDate hoy = LocalDate.now(reloj);
        var pendiente = ReglasSeguimiento.evaluar(c.getEstadoSeguimiento(), c.getUltimoContactoEn(), c.getCreadoEn(),
                c.getProximoContacto(), hoy, params.getDiasSinContacto(), params.getDiasConOferta(), zona).orElse(null);
        LocalDate proximo = ReglasSeguimiento.proximaFecha(c.getEstadoSeguimiento(), c.getUltimoContactoEn(),
                c.getCreadoEn(), c.getProximoContacto(), params.getDiasSinContacto(), params.getDiasConOferta(), zona).orElse(null);
        return new Seguimiento(c.getId(), c.getFuente(), c.getEstadoSeguimiento(), c.getUltimoContactoEn(), proximo,
                c.getMotivoDescarte(), pendiente, dtos);
    }

    // ---------- Apoyo ----------

    private void aplicarEstado(Cliente cliente, EstadoSeguimiento estado, String motivo) {
        if (estado == EstadoSeguimiento.DESCARTADO && (motivo == null || motivo.isBlank())) {
            throw new ReglaNegocioException("Para descartar a un cliente escribe el motivo (por ejemplo: «compró en otro lado»).");
        }
        cliente.cambiarEstado(estado, motivo == null ? null : motivo.strip());
    }

    /** Compra: el tope de compra de siempre. Arriendo: el canon máximo es el % de cuota máxima sobre el ingreso. */
    private BigDecimal tope(Long inmobiliariaId, Cliente c, ParametrosInmobiliaria params) {
        if (c.getIntencion() == Intencion.ARRENDAR) {
            return c.getIngresoFamiliar().multiply(params.getPctCuotaMaxIngreso()).setScale(0, RoundingMode.DOWN);
        }
        try {
            return presupuestos.calcular(inmobiliariaId, c.getId(), null, null, false).presupuesto().topeDeCompra();
        } catch (RuntimeException sinTasa) {
            return null;
        }
    }

    private Map<Long, String> nombresDeAsesores(Long inmobiliariaId, List<Cliente> lista) {
        Set<Long> ids = lista.stream().map(Cliente::getAsesorId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        return usuarios.findAllById(ids).stream().filter(u -> u.getInmobiliariaId().equals(inmobiliariaId))
                .collect(Collectors.toMap(Usuario::getId, Usuario::getNombre));
    }

    private ParametrosInmobiliaria params(Long inmobiliariaId) {
        return parametros.findById(inmobiliariaId).orElseGet(() -> new ParametrosInmobiliaria(inmobiliariaId));
    }

    private String nombreInmobiliaria(UsuarioActual usuario) {
        return inmobiliarias.findById(usuario.inmobiliariaId()).map(i -> i.getNombre()).orElse("la inmobiliaria");
    }

    private static String primerNombre(String nombre) {
        String limpio = nombre.strip();
        int espacio = limpio.indexOf(' ');
        return espacio < 0 ? limpio : limpio.substring(0, espacio);
    }
}
