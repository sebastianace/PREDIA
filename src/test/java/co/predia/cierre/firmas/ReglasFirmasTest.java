package co.predia.cierre.firmas;

import co.predia.cierre.firmas.ReglasFirmas.Grupo;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ReglasFirmasTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 29);

    @Test
    void sinFechaVaAlFinal() {
        assertThat(ReglasFirmas.clasificar(null, HOY)).isEqualTo(Grupo.SIN_FECHA);
        assertThat(ReglasFirmas.diasRestantes(null, HOY)).isNull();
    }

    @Test
    void unaFechaPasadaEsFechaVencidaYLosDiasSonNegativos() {
        assertThat(ReglasFirmas.clasificar(HOY.minusDays(1), HOY)).isEqualTo(Grupo.FECHA_VENCIDA);
        assertThat(ReglasFirmas.diasRestantes(HOY.minusDays(2), HOY)).isEqualTo(-2);
    }

    @Test
    void hoyYLosSiguientesSieteDiasSonEstaSemana() {
        assertThat(ReglasFirmas.clasificar(HOY, HOY)).isEqualTo(Grupo.ESTA_SEMANA);
        assertThat(ReglasFirmas.diasRestantes(HOY, HOY)).isZero();
        assertThat(ReglasFirmas.clasificar(HOY.plusDays(7), HOY)).isEqualTo(Grupo.ESTA_SEMANA);
    }

    @Test
    void despuesDeLaVentanaEsMasAdelante() {
        assertThat(ReglasFirmas.clasificar(HOY.plusDays(8), HOY)).isEqualTo(Grupo.MAS_ADELANTE);
        assertThat(ReglasFirmas.diasRestantes(HOY.plusDays(16), HOY)).isEqualTo(16);
    }

    @Test
    void losGruposSeDeclaranEnElOrdenEnQueSeMuestran() {
        assertThat(Grupo.values()).containsExactly(Grupo.FECHA_VENCIDA, Grupo.ESTA_SEMANA, Grupo.MAS_ADELANTE,
                Grupo.SIN_FECHA);
    }
}
