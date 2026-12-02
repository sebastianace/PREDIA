package co.predia.cierre.firmas;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * En qué grupo de «Firmas próximas» cae un negocio, según su fecha tentativa de firma. Lógica pura: los días se cuentan
 * entre fechas (sin horas), así que no dependen del momento del día en que se consulte.
 */
public final class ReglasFirmas {

    /** «Esta semana»: de hoy a 7 días. Más allá, «Más adelante». */
    public static final int VENTANA_DIAS = 7;

    private ReglasFirmas() {
    }

    /** Declarados en el orden en que se muestran. */
    public enum Grupo { FECHA_VENCIDA, ESTA_SEMANA, MAS_ADELANTE, SIN_FECHA }

    public static Grupo clasificar(LocalDate fechaFirma, LocalDate hoy) {
        if (fechaFirma == null) {
            return Grupo.SIN_FECHA;
        }
        if (fechaFirma.isBefore(hoy)) {
            return Grupo.FECHA_VENCIDA;
        }
        return diasRestantes(fechaFirma, hoy) <= VENTANA_DIAS ? Grupo.ESTA_SEMANA : Grupo.MAS_ADELANTE;
    }

    /** Días hasta la firma; negativo si la fecha ya pasó; null si no hay fecha. */
    public static Long diasRestantes(LocalDate fechaFirma, LocalDate hoy) {
        return fechaFirma == null ? null : ChronoUnit.DAYS.between(hoy, fechaFirma);
    }
}
