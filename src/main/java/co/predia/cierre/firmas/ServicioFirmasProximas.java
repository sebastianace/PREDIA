package co.predia.cierre.firmas;

import co.predia.cierre.negocio.EstadoNegocio;
import co.predia.cierre.negocio.Negocio;
import co.predia.cierre.negocio.NegocioRepository;
import co.predia.cierre.negocio.Propietario;
import co.predia.cierre.negocio.PropietarioRepository;
import co.predia.cierre.recordatorios.EstadoRecordatorio;
import co.predia.cierre.recordatorios.RecordatorioRepository;
import co.predia.cierre.reglas.EstadoDocumental;
import co.predia.cierre.reglas.EstadoRequisito;
import co.predia.cierre.reglas.ServicioEstadoDocumental;
import co.predia.comun.seguridad.UsuarioActual;
import co.predia.inventario.Inmueble;
import co.predia.inventario.InmuebleRepository;
import co.predia.seguimiento.EnlaceWhatsapp;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * «Firmas próximas»: los negocios abiertos ordenados por la fecha de firma, con los días que faltan y qué papeles faltan.
 * No calcula nada nuevo: el semáforo y los faltantes salen del mismo motor de reglas de siempre
 * ({@link ServicioEstadoDocumental}). El administrador ve toda la inmobiliaria; el asesor, sus negocios.
 */
@Service
public class ServicioFirmasProximas {

    private final NegocioRepository negocios;
    private final ServicioEstadoDocumental estadoDocumental;
    private final InmuebleRepository inmuebles;
    private final PropietarioRepository propietarios;
    private final RecordatorioRepository recordatorios;
    private final Clock reloj;

    public ServicioFirmasProximas(NegocioRepository negocios, ServicioEstadoDocumental estadoDocumental,
                                  InmuebleRepository inmuebles, PropietarioRepository propietarios,
                                  RecordatorioRepository recordatorios, Clock reloj) {
        this.negocios = negocios;
        this.estadoDocumental = estadoDocumental;
        this.inmuebles = inmuebles;
        this.propietarios = propietarios;
        this.recordatorios = recordatorios;
        this.reloj = reloj;
    }

    public record Pendiente(String nombre, String estado) {
    }

    public record Firma(Long negocioId, String inmueble, String propietario, LocalDate fechaFirma, Long diasRestantes,
                        ReglasFirmas.Grupo grupo, boolean listoParaFirmar, String semaforo, int faltan, int vencidos,
                        int porVencer, List<Pendiente> pendientes, boolean propietarioConWhatsapp,
                        boolean tieneRecordatorioPorAprobar) {
    }

    /** {@code requierenAtencion}: con la firma vencida o esta semana y todavía con documentos por resolver. */
    public record Respuesta(LocalDate fecha, int negociosAbiertos, int requierenAtencion, int listosParaFirmar,
                            int sinFecha, List<Firma> firmas) {
    }

    @Transactional(readOnly = true)
    public Respuesta firmas(UsuarioActual usuario) {
        return firmas(usuario, LocalDate.now(reloj));
    }

    public Respuesta firmas(UsuarioActual usuario, LocalDate hoy) {
        Long tenant = usuario.inmobiliariaId();
        List<Negocio> abiertos = usuario.esAdmin()
                ? negocios.findByInmobiliariaIdAndEstadoOrderByCreadoEnDesc(tenant, EstadoNegocio.ABIERTO)
                : negocios.findByInmobiliariaIdAndAsesorIdAndEstadoOrderByCreadoEnDesc(tenant, usuario.id(),
                EstadoNegocio.ABIERTO);

        List<Firma> firmas = new ArrayList<>();
        for (Negocio negocio : abiertos) {
            EstadoDocumental ed = estadoDocumental.calcular(negocio, hoy);
            String titulo = inmuebles.findByIdAndInmobiliariaId(negocio.getInmuebleId(), tenant)
                    .map(Inmueble::getTitulo).orElse("");
            Propietario propietario = propietarios.findByIdAndInmobiliariaId(negocio.getPropietarioId(), tenant)
                    .orElse(null);
            List<EstadoDocumental.Item> faltantes = ed.items().stream()
                    .filter(i -> i.obligatorio() && i.estado() != EstadoRequisito.RECIBIDO
                            && i.estado() != EstadoRequisito.NO_APLICA).toList();
            LocalDate fecha = negocio.getFechaFirmaTentativa();
            firmas.add(new Firma(negocio.getId(), titulo, propietario == null ? "" : propietario.getNombre(), fecha,
                    ReglasFirmas.diasRestantes(fecha, hoy), ReglasFirmas.clasificar(fecha, hoy),
                    ed.listoParaFirmar(), ed.semaforo(), ed.faltan(),
                    (int) faltantes.stream().filter(i -> i.estado() == EstadoRequisito.VENCIDO).count(),
                    (int) faltantes.stream().filter(i -> i.estado() == EstadoRequisito.POR_VENCER).count(),
                    faltantes.stream().map(i -> new Pendiente(i.nombre(), i.estado().name())).toList(),
                    propietario != null && EnlaceWhatsapp.normalizar(propietario.getTelefono()) != null,
                    recordatorios.existsByNegocioIdAndEstado(negocio.getId(), EstadoRecordatorio.SUGERIDO)));
        }
        firmas.sort(Comparator.comparing(Firma::grupo)
                .thenComparing(Firma::fechaFirma, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Firma::inmueble).thenComparing(Firma::negocioId));

        int atencion = (int) firmas.stream().filter(f -> !f.listoParaFirmar()
                && (f.grupo() == ReglasFirmas.Grupo.FECHA_VENCIDA || f.grupo() == ReglasFirmas.Grupo.ESTA_SEMANA)).count();
        return new Respuesta(hoy, abiertos.size(), atencion, (int) firmas.stream().filter(Firma::listoParaFirmar).count(),
                (int) firmas.stream().filter(f -> f.grupo() == ReglasFirmas.Grupo.SIN_FECHA).count(), List.copyOf(firmas));
    }
}
