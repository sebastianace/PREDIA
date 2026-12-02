package co.predia.cierre.negocio;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMin;
import java.time.Instant;
import java.math.BigDecimal;
import co.predia.cierre.reglas.EstadoDocumental;
import co.predia.perfil.FotoPerfilRepositorio;
import co.predia.perfil.SujetoFoto;
import co.predia.cierre.reglas.ServicioEstadoDocumental;
import co.predia.clientes.Cliente;
import co.predia.clientes.ClienteRepository;
import co.predia.comun.seguridad.SesionActual;
import co.predia.comun.web.RecursoNoEncontradoException;
import co.predia.inmobiliaria.Usuario;
import co.predia.inmobiliaria.UsuarioRepository;
import co.predia.inventario.Inmueble;
import co.predia.inventario.InmuebleRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Negocios de venta y el estado de los documentos del vendedor. Siempre dentro de la inmobiliaria del usuario. */
@RestController
@RequestMapping("/api/negocios")
@Tag(name = "Cierre del negocio")
public class NegocioController {

    private final AccesoNegocios acceso;
    private final NegocioService servicio;
    private final ServicioEstadoDocumental estadoDocumental;
    private final InmuebleRepository inmuebles;
    private final PropietarioRepository propietarios;
    private final ClienteRepository clientes;
    private final UsuarioRepository usuarios;
    private final SesionActual sesion;
    private final FotoPerfilRepositorio fotos;
    private final ServicioCierreNegocio cierre;

    public NegocioController(AccesoNegocios acceso, NegocioService servicio,
                             ServicioEstadoDocumental estadoDocumental, InmuebleRepository inmuebles,
                             PropietarioRepository propietarios, ClienteRepository clientes,
                             UsuarioRepository usuarios, SesionActual sesion, FotoPerfilRepositorio fotos,
                             ServicioCierreNegocio cierre) {
        this.cierre = cierre;
        this.acceso = acceso;
        this.fotos = fotos;
        this.servicio = servicio;
        this.estadoDocumental = estadoDocumental;
        this.inmuebles = inmuebles;
        this.propietarios = propietarios;
        this.clientes = clientes;
        this.usuarios = usuarios;
        this.sesion = sesion;
    }

    @GetMapping
    @Operation(summary = "Lista los negocios con su semáforo. Un asesor ve solo los suyos; el administrador, todos. "
            + "Con eliminados=true (solo administrador) lista los eliminados")
    public List<NegocioDto> listar(@RequestParam(required = false) EstadoNegocio estado,
                                   @RequestParam(defaultValue = "false") boolean eliminados) {
        return acceso.listar(sesion.usuario(), estado, eliminados).stream().map(this::dto).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un negocio")
    public NegocioDto detalle(@PathVariable Long id) {
        return dto(buscar(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Abre un negocio: une el inmueble, el vendedor, el comprador y la fecha tentativa de firma")
    public NegocioDto crear(@Valid @RequestBody SolicitudNegocio s) {
        Negocio negocio = servicio.crear(sesion.usuario(), s.aDatos());
        return dto(negocio);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualiza el negocio (fecha de firma, apoderado, hipoteca, estado)")
    public NegocioDto actualizar(@PathVariable Long id, @Valid @RequestBody SolicitudNegocio s) {
        return dto(servicio.actualizar(sesion.usuario(), id, s.aDatos()));
    }

    @GetMapping("/{id}/estado-documental")
    @Operation(summary = "Qué le falta al vendedor: estado de cada requisito, semáforo y porcentaje de avance")
    public EstadoDocumental estadoDocumental(@PathVariable Long id) {
        return estadoDocumental.calcular(buscar(id));
    }

    @PutMapping("/{id}/requisitos/{requisitoNegocioId}")
    @Operation(summary = "El asesor da un requisito por recibido, lo marca como no aplica o lo reabre. "
            + "Solo él puede pasarlo a RECIBIDO: la IA solo sugiere")
    public EstadoDocumental accion(@PathVariable Long id, @PathVariable Long requisitoNegocioId,
                                   @Valid @RequestBody SolicitudAccion s) {
        servicio.aplicarAccion(sesion.usuario(), id, requisitoNegocioId, s.accion(), s.fechaExpedicion(),
                s.documentoId(), s.nota());
        return estadoDocumental.calcular(buscar(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "«Eliminar» un negocio cerrado o cancelado: se oculta de las listas, pero se conserva (la venta "
            + "sigue contando en el rendimiento) y un administrador puede recuperarlo")
    public NegocioDto eliminar(@PathVariable Long id) {
        return dto(servicio.eliminar(sesion.usuario(), id));
    }

    @PostMapping("/{id}/restaurar")
    @Operation(summary = "Recupera un negocio eliminado (solo administrador)")
    public NegocioDto restaurar(@PathVariable Long id) {
        return dto(servicio.restaurar(sesion.usuario(), id));
    }

    @PostMapping("/{id}/requisitos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agrega un documento a este negocio: uno de la lista que se había quitado, o uno nuevo escrito a mano")
    public EstadoDocumental agregarRequisito(@PathVariable Long id, @Valid @RequestBody SolicitudRequisito s) {
        servicio.agregarRequisito(sesion.usuario(), id, s.requisitoId(), s.nombre(), s.vigenciaDias());
        return estadoDocumental.calcular(buscar(id));
    }

    @DeleteMapping("/{id}/requisitos/{requisitoNegocioId}")
    @Operation(summary = "Quita un documento de este negocio: deja de pedirse y de contar para «listo para firmar»")
    public EstadoDocumental quitarRequisito(@PathVariable Long id, @PathVariable Long requisitoNegocioId) {
        servicio.quitarRequisito(sesion.usuario(), id, requisitoNegocioId);
        return estadoDocumental.calcular(buscar(id));
    }

    @GetMapping("/{id}/requisitos/quitados")
    @Operation(summary = "Los documentos del catálogo que se quitaron de este negocio y se pueden volver a agregar")
    public List<NegocioService.DocumentoQuitado> quitados(@PathVariable Long id) {
        return servicio.quitados(sesion.usuario(), id);
    }

    @PostMapping("/{id}/cerrar")
    @Operation(summary = "Cierra el negocio: la venta se firmó. Lo confirma el asesor del negocio (o un administrador); "
            + "exige la lista de documentos completa y deja el inmueble como vendido")
    public NegocioDto cerrar(@PathVariable Long id, @Valid @RequestBody SolicitudCierre s) {
        return dto(cierre.cerrar(sesion.usuario(), id, s.valorCierre(), s.nota()));
    }

    @PostMapping("/{id}/reabrir")
    @Operation(summary = "Deshace el cierre de un negocio (solo administrador, con una nota)")
    public NegocioDto reabrir(@PathVariable Long id, @Valid @RequestBody SolicitudReapertura s) {
        return dto(cierre.reabrir(sesion.usuario(), id, s.nota()));
    }

    private Negocio buscar(Long id) {
        return acceso.obtener(sesion.usuario(), id);
    }

    private NegocioDto dto(Negocio n) {
        Inmueble inmueble = inmuebles.findByIdAndInmobiliariaId(n.getInmuebleId(), n.getInmobiliariaId()).orElseThrow();
        Propietario propietario = propietarios.findByIdAndInmobiliariaId(n.getPropietarioId(), n.getInmobiliariaId())
                .orElseThrow();
        String comprador = n.getClienteCompradorId() == null ? null
                : clientes.findByIdAndInmobiliariaId(n.getClienteCompradorId(), n.getInmobiliariaId())
                        .map(Cliente::getNombre).orElse(null);
        String asesor = usuarios.findById(n.getAsesorId()).map(Usuario::getNombre).orElse(null);
        EstadoDocumental ed = estadoDocumental.calcular(n);
        return new NegocioDto(n.getId(), n.getInmuebleId(), inmueble.getTitulo(), n.getPropietarioId(),
                propietario.getNombre(), n.getClienteCompradorId(), comprador, n.getAsesorId(), asesor,
                n.getFechaFirmaTentativa(), n.isActuaPorApoderado(), n.getHipotecaVigente(), n.getEstado(),
                ed.listoParaFirmar(), ed.semaforo(), ed.faltan(), ed.porcentajeAvance(),
                fotos.version(n.getInmobiliariaId(), SujetoFoto.PROPIETARIO, n.getPropietarioId()).orElse(null),
                n.getClienteCompradorId() == null ? null
                        : fotos.version(n.getInmobiliariaId(), SujetoFoto.CLIENTE, n.getClienteCompradorId()).orElse(null),
                fotos.version(n.getInmobiliariaId(), SujetoFoto.USUARIO, n.getAsesorId()).orElse(null),
                n.getFirmadoEn(), n.getValorCierre(), n.getNotaCierre(), inmueble.getPrecioVenta(),
                n.getEstado() == EstadoNegocio.ABIERTO && (sesion.usuario().esAdmin()
                        || n.getAsesorId().equals(sesion.usuario().id())),
                n.isArchivado(), n.getEstado() != EstadoNegocio.ABIERTO && !n.isArchivado());
    }

    public record SolicitudNegocio(Long inmuebleId, @NotNull Long propietarioId, Long clienteCompradorId,
                                   LocalDate fechaFirmaTentativa, boolean actuaPorApoderado,
                                   HipotecaVigente hipotecaVigente, EstadoNegocio estado) {
        NegocioService.Datos aDatos() {
            return new NegocioService.Datos(inmuebleId, propietarioId, clienteCompradorId, fechaFirmaTentativa,
                    actuaPorApoderado, hipotecaVigente, estado);
        }
    }

    public record SolicitudAccion(@NotNull AccionRequisito accion, LocalDate fechaExpedicion, Long documentoId,
                                  @Size(max = 500) String nota) {
    }

    public record SolicitudCierre(@DecimalMin(value = "0", inclusive = false) BigDecimal valorCierre,
                                  @Size(max = 500) String nota) {
    }

    public record SolicitudReapertura(@NotBlank @Size(max = 500) String nota) {
    }

    public record NegocioDto(Long id, Long inmuebleId, String inmuebleTitulo, Long propietarioId,
                             String propietarioNombre, Long clienteCompradorId, String clienteCompradorNombre,
                             Long asesorId, String asesorNombre, LocalDate fechaFirmaTentativa,
                             boolean actuaPorApoderado, HipotecaVigente hipotecaVigente, EstadoNegocio estado,
                             boolean listoParaFirmar, String semaforo, int faltan, int porcentajeAvance,
                             String propietarioFotoVersion, String clienteCompradorFotoVersion, String asesorFotoVersion,
                             Instant firmadoEn, BigDecimal valorCierre, String notaCierre, BigDecimal precioPublicado,
                             boolean puedeCerrar, boolean eliminado, boolean puedeEliminar) {
    }

    public record SolicitudRequisito(Long requisitoId, @Size(max = 200) String nombre, Integer vigenciaDias) {
    }
}
