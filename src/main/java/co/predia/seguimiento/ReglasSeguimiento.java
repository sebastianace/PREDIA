package co.predia.seguimiento;

import co.predia.clientes.EstadoSeguimiento;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Decide si a un cliente hay que escribirle hoy. Lógica pura en Java, sin IA ni Spring: la IA solo redacta el mensaje.
 * <ul>
 *   <li>COMPRADO y DESCARTADO nunca aparecen.</li>
 *   <li>Si el asesor fijó o pospuso el próximo contacto, manda esa fecha: no aparece antes y aparece desde ese día.</li>
 *   <li>Si no, aparece al cumplirse los días sin contacto de la inmobiliaria (3 por defecto), contados desde el último
 *       contacto o, si nunca se le ha escrito, desde que se creó. Con una oferta en curso el plazo es de 2 días.</li>
 * </ul>
 */
public final class ReglasSeguimiento {

    /** Con una oferta abierta no se deja enfriar la conversación: se vuelve a escribir a los 2 días. */
    public static final int DIAS_CON_OFERTA = 2;

    private ReglasSeguimiento() {
    }

    public enum Motivo {
        SIN_PRIMER_MENSAJE, SIN_CONTACTO, VISITA_SIN_RESPUESTA, OFERTA_SIN_MOVIMIENTO
    }

    /** {@code urgencia} solo sirve para ordenar la bandeja: más alta, primero. */
    public record Pendiente(Motivo motivo, long diasSinContacto, int urgencia) {
    }

    public static Optional<Pendiente> evaluar(EstadoSeguimiento estado, Instant ultimoContacto, Instant creadoEn,
                                              LocalDate proximoContacto, LocalDate hoy, int diasSinContacto,
                                              ZoneId zona) {
        return evaluar(estado, ultimoContacto, creadoEn, proximoContacto, hoy, diasSinContacto, DIAS_CON_OFERTA, zona);
    }

    public static Optional<Pendiente> evaluar(EstadoSeguimiento estado, Instant ultimoContacto, Instant creadoEn,
                                              LocalDate proximoContacto, LocalDate hoy, int diasSinContacto,
                                              int diasConOferta, ZoneId zona) {
        if (estado.estaCerrado()) {
            return Optional.empty();
        }
        LocalDate referencia = referencia(ultimoContacto, creadoEn, hoy, zona);
        long dias = Math.max(0, ChronoUnit.DAYS.between(referencia, hoy));

        if (proximoContacto != null) {
            if (proximoContacto.isAfter(hoy)) {
                return Optional.empty();
            }
        } else {
            int plazo = estado == EstadoSeguimiento.CON_OFERTA ? Math.min(diasConOferta, diasSinContacto)
                    : diasSinContacto;
            if (dias < plazo) {
                return Optional.empty();
            }
        }
        Motivo motivo = switch (estado) {
            case CON_OFERTA -> Motivo.OFERTA_SIN_MOVIMIENTO;
            case VISITA_HECHA -> Motivo.VISITA_SIN_RESPUESTA;
            case NUEVO -> ultimoContacto == null ? Motivo.SIN_PRIMER_MENSAJE : Motivo.SIN_CONTACTO;
            default -> Motivo.SIN_CONTACTO;
        };
        return Optional.of(new Pendiente(motivo, dias, base(estado) + (int) Math.min(dias, 99)));
    }

    /**
     * La fecha en la que le toca el próximo mensaje: la que fijó el asesor o, si no, el último contacto más el plazo.
     * Vacío si el cliente ya está cerrado.
     */
    public static Optional<LocalDate> proximaFecha(EstadoSeguimiento estado, Instant ultimoContacto, Instant creadoEn,
                                                   LocalDate proximoContacto, int diasSinContacto, ZoneId zona) {
        return proximaFecha(estado, ultimoContacto, creadoEn, proximoContacto, diasSinContacto, DIAS_CON_OFERTA, zona);
    }

    public static Optional<LocalDate> proximaFecha(EstadoSeguimiento estado, Instant ultimoContacto, Instant creadoEn,
                                                   LocalDate proximoContacto, int diasSinContacto, int diasConOferta,
                                                   ZoneId zona) {
        if (estado.estaCerrado()) {
            return Optional.empty();
        }
        if (proximoContacto != null) {
            return Optional.of(proximoContacto);
        }
        LocalDate referencia = referencia(ultimoContacto, creadoEn, LocalDate.now(zona), zona);
        int plazo = estado == EstadoSeguimiento.CON_OFERTA ? Math.min(diasConOferta, diasSinContacto) : diasSinContacto;
        return Optional.of(referencia.plusDays(plazo));
    }

    /** Desde cuándo se cuentan los días: el último contacto o, si nunca se le escribió, la creación del cliente. */
    private static LocalDate referencia(Instant ultimo, Instant creado, LocalDate porDefecto, ZoneId zona) {
        Instant base = ultimo != null ? ultimo : creado;
        return base == null ? porDefecto : base.atZone(zona).toLocalDate();
    }

    private static int base(EstadoSeguimiento estado) {
        return switch (estado) {
            case CON_OFERTA -> 300;
            case VISITA_HECHA -> 200;
            case NUEVO -> 100;
            default -> 0;
        };
    }
}
