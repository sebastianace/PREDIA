package co.predia.cierre.negocio;

import co.predia.cierre.catalogo.CatalogoService;
import co.predia.cierre.catalogo.RequisitoCatalogo;
import co.predia.cierre.catalogo.RequisitoCatalogoRepository;
import co.predia.cierre.catalogo.ReglaVigencia;
import co.predia.clientes.AccesoClientes;
import co.predia.clientes.ClienteRepository;
import co.predia.comun.seguridad.UsuarioActual;
import co.predia.comun.web.RecursoNoEncontradoException;
import co.predia.comun.web.ReglaNegocioException;
import co.predia.expedientes.Documento;
import co.predia.expedientes.DocumentoRepository;
import co.predia.inventario.Inmueble;
import co.predia.inventario.InmuebleRepository;
import co.predia.inventario.Operacion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Crea los negocios con su lista de requisitos y registra lo que hace el asesor sobre cada uno. */
@Service
public class NegocioService {

    private final NegocioRepository negocios;
    private final AccesoNegocios accesoNegocios;
    private final InmuebleRepository inmuebles;
    private final PropietarioRepository propietarios;
    private final ClienteRepository clientes;
    private final AccesoClientes acceso;
    private final RequisitoNegocioRepository requisitosNegocio;
    private final RequisitoCatalogoRepository catalogo;
    private final CatalogoService catalogoService;
    private final DocumentoRepository documentos;
    private final Clock reloj;

    public NegocioService(NegocioRepository negocios, InmuebleRepository inmuebles,
                          PropietarioRepository propietarios, ClienteRepository clientes,
                          RequisitoNegocioRepository requisitosNegocio, RequisitoCatalogoRepository catalogo,
                          CatalogoService catalogoService, DocumentoRepository documentos, Clock reloj,
                          AccesoClientes acceso, AccesoNegocios accesoNegocios) {
        this.acceso = acceso;
        this.accesoNegocios = accesoNegocios;
        this.negocios = negocios;
        this.inmuebles = inmuebles;
        this.propietarios = propietarios;
        this.clientes = clientes;
        this.requisitosNegocio = requisitosNegocio;
        this.catalogo = catalogo;
        this.catalogoService = catalogoService;
        this.documentos = documentos;
        this.reloj = reloj;
    }

    public record Datos(Long inmuebleId, Long propietarioId, Long clienteCompradorId, LocalDate fechaFirmaTentativa,
                        boolean actuaPorApoderado, HipotecaVigente hipotecaVigente, EstadoNegocio estado) {
    }

    @Transactional
    public Negocio crear(UsuarioActual usuario, Datos d) {
        Long tenant = usuario.inmobiliariaId();
        if (d.inmuebleId() == null) {
            throw new ReglaNegocioException("Indica el inmueble del negocio.");
        }
        Inmueble inmueble = inmuebles.findByIdAndInmobiliariaId(d.inmuebleId(), tenant)
                .orElseThrow(() -> new RecursoNoEncontradoException("Inmueble", d.inmuebleId()));
        if (inmueble.getOperacion() != Operacion.VENTA) {
            throw new ReglaNegocioException("El cierre de negocio, con los documentos del vendedor, aplica a "
                    + "inmuebles en venta.");
        }
        validarParticipantes(usuario, d);

        Negocio negocio = new Negocio(tenant, inmueble.getId(), usuario.id());
        negocio.actualizar(d.propietarioId(), d.clienteCompradorId(), d.fechaFirmaTentativa(),
                d.actuaPorApoderado(), d.hipotecaVigente() == null ? HipotecaVigente.DESCONOCIDO : d.hipotecaVigente(),
                EstadoNegocio.ABIERTO);
        negocios.save(negocio);

        // Cada requisito activo del catálogo arranca PENDIENTE; el motor decide después cuáles aplican.
        for (RequisitoCatalogo r : catalogoService.asegurar(tenant)) {
            if (r.isActivo()) {
                requisitosNegocio.save(new RequisitoNegocio(tenant, negocio.getId(), r.getId()));
            }
        }
        return negocio;
    }

    @Transactional
    public Negocio actualizar(UsuarioActual usuario, Long negocioId, Datos d) {
        Long tenant = usuario.inmobiliariaId();
        Negocio negocio = accesoNegocios.obtener(usuario, negocioId);
        validarParticipantes(usuario, d);
        EstadoNegocio estadoActual = negocio.getEstado();
        EstadoNegocio nuevo = d.estado() == null ? estadoActual : d.estado();
        // Una venta solo se registra con «Cerrar negocio» (que exige la lista de documentos y deja quién la confirmó) y
        // solo un administrador la deshace: por aquí el estado FIRMADO ni se pone ni se quita.
        if (nuevo == EstadoNegocio.FIRMADO && estadoActual != EstadoNegocio.FIRMADO) {
            throw new ReglaNegocioException("Un negocio se da por firmado con «Cerrar negocio», no editando su estado.");
        }
        if (estadoActual == EstadoNegocio.FIRMADO && nuevo != EstadoNegocio.FIRMADO) {
            throw new ReglaNegocioException("Un negocio firmado solo lo reabre un administrador.");
        }
        negocio.actualizar(d.propietarioId(), d.clienteCompradorId(), d.fechaFirmaTentativa(),
                d.actuaPorApoderado(), d.hipotecaVigente() == null ? HipotecaVigente.DESCONOCIDO : d.hipotecaVigente(),
                estadoActual);
        negocio.cambiarEstadoSinCierre(nuevo, java.time.Instant.now(reloj));
        return negocios.save(negocio);
    }

    @Transactional
    public void aplicarAccion(UsuarioActual usuario, Long negocioId, Long requisitoNegocioId, AccionRequisito accion,
                              LocalDate fechaExpedicion, Long documentoId, String nota) {
        Long tenant = usuario.inmobiliariaId();
        Negocio negocio = accesoNegocios.obtener(usuario, negocioId);
        RequisitoNegocio fila = requisitosNegocio.findByIdAndNegocioIdAndInmobiliariaId(requisitoNegocioId,
                        negocioId, tenant)
                .orElseThrow(() -> new RecursoNoEncontradoException("Requisito del negocio", requisitoNegocioId));

        switch (accion) {
            case RECIBIR -> recibir(usuario, negocio, fila, fechaExpedicion, documentoId, nota);
            case NO_APLICA -> fila.marcarNoAplica(usuario.id(), nota);
            case REABRIR -> fila.reabrir();
        }
        requisitosNegocio.save(fila);
    }

    // ---------- Eliminar (ocultar) un negocio cerrado o cancelado ----------

    /** «Eliminar»: solo un negocio cerrado o cancelado; se oculta de las listas pero se conserva (y la venta sigue contando). */
    @Transactional
    public Negocio eliminar(UsuarioActual usuario, Long negocioId) {
        Negocio negocio = accesoNegocios.obtener(usuario, negocioId);
        if (negocio.getEstado() == EstadoNegocio.ABIERTO) {
            throw new ReglaNegocioException("Solo se puede eliminar un negocio cerrado o cancelado. Si no va a seguir, "
                    + "cancélalo primero.");
        }
        if (!negocio.isArchivado()) {
            negocio.archivar(usuario.id(), java.time.Instant.now(reloj));
            negocios.save(negocio);
        }
        return negocio;
    }

    /** Solo el administrador recupera un negocio eliminado. */
    @Transactional
    public Negocio restaurar(UsuarioActual usuario, Long negocioId) {
        if (!usuario.esAdmin()) {
            throw new org.springframework.security.access.AccessDeniedException("Solo un administrador recupera negocios.");
        }
        Negocio negocio = accesoNegocios.obtener(usuario, negocioId);
        negocio.restaurar();
        return negocios.save(negocio);
    }

    // ---------- Qué documentos se piden en este negocio ----------

    public record DocumentoQuitado(Long requisitoId, String nombre) {
    }

    /** Quita un documento de este negocio: no se pide ni cuenta para «listo para firmar». Uno escrito a mano se borra. */
    @Transactional
    public void quitarRequisito(UsuarioActual usuario, Long negocioId, Long requisitoNegocioId) {
        Negocio negocio = negocioAbierto(usuario, negocioId);
        RequisitoNegocio fila = requisitosNegocio.findByIdAndNegocioIdAndInmobiliariaId(requisitoNegocioId, negocioId,
                        usuario.inmobiliariaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Requisito del negocio", requisitoNegocioId));
        RequisitoCatalogo requisito = catalogo.findByIdAndInmobiliariaId(fila.getRequisitoId(), usuario.inmobiliariaId())
                .orElseThrow();
        if (requisito.getNegocioId() != null) {
            requisitosNegocio.delete(fila);
            catalogo.delete(requisito);
        } else {
            fila.excluir();
            requisitosNegocio.save(fila);
        }
    }

    /**
     * Agrega un documento al negocio: uno del catálogo que se había quitado ({@code requisitoId}) o uno nuevo escrito a
     * mano ({@code nombre}, con vigencia opcional en días). Un documento escrito a mano vale solo para este negocio.
     */
    @Transactional
    public void agregarRequisito(UsuarioActual usuario, Long negocioId, Long requisitoId, String nombre,
                                 Integer vigenciaDias) {
        Negocio negocio = negocioAbierto(usuario, negocioId);
        Long tenant = usuario.inmobiliariaId();
        if (requisitoId != null) {
            RequisitoCatalogo r = catalogo.findByIdAndInmobiliariaId(requisitoId, tenant)
                    .filter(c -> c.getNegocioId() == null || c.getNegocioId().equals(negocioId))
                    .orElseThrow(() -> new RecursoNoEncontradoException("Requisito", requisitoId));
            RequisitoNegocio fila = requisitosNegocio.findByNegocioIdAndRequisitoId(negocioId, r.getId())
                    .orElseGet(() -> new RequisitoNegocio(tenant, negocioId, r.getId()));
            fila.incluir();
            requisitosNegocio.save(fila);
            return;
        }
        String limpio = nombre == null ? "" : nombre.strip();
        if (limpio.isEmpty()) {
            throw new ReglaNegocioException("Escribe el nombre del documento o elige uno de la lista.");
        }
        if (limpio.length() > 200) {
            throw new ReglaNegocioException("El nombre del documento es demasiado largo (máximo 200 caracteres).");
        }
        if (vigenciaDias != null && (vigenciaDias < 1 || vigenciaDias > 3650)) {
            throw new ReglaNegocioException("La vigencia debe estar entre 1 y 3650 días.");
        }
        RequisitoCatalogo nuevo = catalogo.save(RequisitoCatalogo.paraUnNegocio(tenant, negocioId, limpio, vigenciaDias));
        requisitosNegocio.save(new RequisitoNegocio(tenant, negocioId, nuevo.getId()));
    }

    /** Los documentos del catálogo general que se quitaron de este negocio y se pueden volver a agregar. */
    @Transactional(readOnly = true)
    public List<DocumentoQuitado> quitados(UsuarioActual usuario, Long negocioId) {
        accesoNegocios.obtener(usuario, negocioId);
        java.util.Set<Long> excluidos = requisitosNegocio.findByNegocioId(negocioId).stream()
                .filter(RequisitoNegocio::isExcluido).map(RequisitoNegocio::getRequisitoId)
                .collect(java.util.stream.Collectors.toSet());
        return catalogoService.asegurar(usuario.inmobiliariaId()).stream()
                .filter(r -> excluidos.contains(r.getId()))
                .map(r -> new DocumentoQuitado(r.getId(), r.getNombre())).toList();
    }

    private Negocio negocioAbierto(UsuarioActual usuario, Long negocioId) {
        Negocio negocio = accesoNegocios.obtener(usuario, negocioId);
        if (negocio.getEstado() != EstadoNegocio.ABIERTO) {
            throw new ReglaNegocioException("Los documentos de un negocio cerrado o cancelado ya no se cambian.");
        }
        return negocio;
    }

    private void recibir(UsuarioActual usuario, Negocio negocio, RequisitoNegocio fila, LocalDate fechaExpedicion,
                         Long documentoId, String nota) {
        RequisitoCatalogo requisito = catalogo.findByIdAndInmobiliariaId(fila.getRequisitoId(),
                usuario.inmobiliariaId()).orElseThrow();
        LocalDate fecha = fechaExpedicion;
        if (documentoId != null) {
            Documento documento = documentos.findByIdAndInmobiliariaId(documentoId, usuario.inmobiliariaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Documento", documentoId));
            boolean delNegocio = negocio.getId().equals(documento.getNegocioId())
                    || negocio.getInmuebleId().equals(documento.getInmuebleId());
            if (!delNegocio) {
                throw new ReglaNegocioException("Ese documento no pertenece a este negocio ni a su inmueble.");
            }
            if (fecha == null) {
                // Sin fecha explícita se propone la que el asesor ya confirmó, o la que sugirió la IA.
                fecha = documento.getFechaExpedicionConfirmada() != null ? documento.getFechaExpedicionConfirmada()
                        : documento.getFechaExpedicionSugerida();
            }
        }
        if (requisito.getReglaVigencia() != ReglaVigencia.NINGUNA && fecha == null) {
            throw new ReglaNegocioException("Indica la fecha de expedición: este documento tiene vigencia y " + co.predia.comun.Producto.NOMBRE + " la "
                    + "necesita para saber hasta cuándo sirve.");
        }
        if (fecha != null && fecha.isAfter(LocalDate.now(reloj))) {
            throw new ReglaNegocioException("La fecha de expedición no puede ser futura.");
        }
        fila.recibir(documentoId, fecha, usuario.id(), nota);
    }

    private void validarParticipantes(UsuarioActual usuario, Datos d) {
        Long tenant = usuario.inmobiliariaId();
        propietarios.findByIdAndInmobiliariaId(d.propietarioId(), tenant)
                .orElseThrow(() -> new RecursoNoEncontradoException("Propietario", d.propietarioId()));
        if (d.clienteCompradorId() != null) {
            acceso.obtener(usuario, d.clienteCompradorId());
        }
    }
}
