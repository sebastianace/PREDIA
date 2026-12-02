package co.predia.seguimiento;

import co.predia.clientes.EstadoSeguimiento;
import co.predia.seguimiento.ReglasSeguimiento.Motivo;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class ReglasSeguimientoTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final LocalDate HOY = LocalDate.of(2026, 11, 29);

    private static Instant hace(int dias) {
        return HOY.minusDays(dias).atTime(10, 0).atZone(BOGOTA).toInstant();
    }

    private static java.util.Optional<ReglasSeguimiento.Pendiente> evaluar(EstadoSeguimiento estado, Instant ultimo,
                                                                          Instant creado, LocalDate proximo, int dias) {
        return ReglasSeguimiento.evaluar(estado, ultimo, creado, proximo, HOY, dias, BOGOTA);
    }

    @Test
    void unClienteCerradoNuncaApareceAunqueLleveMesesSinContacto() {
        assertThat(evaluar(EstadoSeguimiento.COMPRADO, hace(90), hace(100), null, 3)).isEmpty();
        assertThat(evaluar(EstadoSeguimiento.DESCARTADO, hace(90), hace(100), null, 3)).isEmpty();
    }

    @Test
    void apareceAlCumplirseLosDiasSinContactoYNoAntes() {
        assertThat(evaluar(EstadoSeguimiento.CONVERSANDO, hace(2), hace(10), null, 3)).isEmpty();
        var tres = evaluar(EstadoSeguimiento.CONVERSANDO, hace(3), hace(10), null, 3);
        assertThat(tres).isPresent();
        assertThat(tres.get().diasSinContacto()).isEqualTo(3);
        assertThat(tres.get().motivo()).isEqualTo(Motivo.SIN_CONTACTO);
    }

    @Test
    void siNuncaSeLeEscribioLaCuentaArrancaEnLaCreacionYElMotivoLoDice() {
        var p = evaluar(EstadoSeguimiento.NUEVO, null, hace(4), null, 3);
        assertThat(p).isPresent();
        assertThat(p.get().motivo()).isEqualTo(Motivo.SIN_PRIMER_MENSAJE);
        assertThat(p.get().diasSinContacto()).isEqualTo(4);
        assertThat(evaluar(EstadoSeguimiento.NUEVO, null, hace(1), null, 3)).isEmpty();
    }

    @Test
    void conUnaOfertaAbiertaSeVuelveAEscribirALosDosDias() {
        assertThat(evaluar(EstadoSeguimiento.CON_OFERTA, hace(1), hace(10), null, 3)).isEmpty();
        var p = evaluar(EstadoSeguimiento.CON_OFERTA, hace(2), hace(10), null, 3);
        assertThat(p).isPresent();
        assertThat(p.get().motivo()).isEqualTo(Motivo.OFERTA_SIN_MOVIMIENTO);
    }

    @Test
    void siLaInmobiliariaPideUnDiaLaOfertaNoEsperaMasQueEso() {
        assertThat(evaluar(EstadoSeguimiento.CON_OFERTA, hace(1), hace(10), null, 1)).isPresent();
    }

    @Test
    void despuesDeUnaVisitaElMotivoEsPreguntarleComoLeFue() {
        var p = evaluar(EstadoSeguimiento.VISITA_HECHA, hace(5), hace(20), null, 3);
        assertThat(p.get().motivo()).isEqualTo(Motivo.VISITA_SIN_RESPUESTA);
    }

    @Test
    void unProximoContactoFuturoEscondeAlClienteAunqueLleveMuchosDias() {
        assertThat(evaluar(EstadoSeguimiento.CONVERSANDO, hace(20), hace(30), HOY.plusDays(1), 3)).isEmpty();
    }

    @Test
    void unProximoContactoDeHoyOPasadoHaceQueApareznaAunqueSeanPocosDias() {
        assertThat(evaluar(EstadoSeguimiento.CONVERSANDO, hace(0), hace(30), HOY, 3)).isPresent();
        assertThat(evaluar(EstadoSeguimiento.CONVERSANDO, hace(0), hace(30), HOY.minusDays(2), 3)).isPresent();
    }

    @Test
    void laBandejaSeOrdenaPorEstadoYLuegoPorDiasSinContacto() {
        int oferta = evaluar(EstadoSeguimiento.CON_OFERTA, hace(2), hace(9), null, 3).get().urgencia();
        int visita = evaluar(EstadoSeguimiento.VISITA_HECHA, hace(8), hace(9), null, 3).get().urgencia();
        int nuevo = evaluar(EstadoSeguimiento.NUEVO, null, hace(9), null, 3).get().urgencia();
        int conversando = evaluar(EstadoSeguimiento.CONVERSANDO, hace(40), hace(90), null, 3).get().urgencia();
        assertThat(oferta).isGreaterThan(visita);
        assertThat(visita).isGreaterThan(nuevo);
        assertThat(nuevo).isGreaterThan(conversando);
    }

    @Test
    void losDiasSeCuentanEnLaFechaDeColombiaNoEnUtc() {
        // 9:00 p. m. del día 26 en Bogotá ya es el día 27 en UTC; para el asesor sigue siendo el 26: 3 días hasta el 29.
        Instant ultimo = LocalDate.of(2026, 11, 26).atTime(21, 0).atZone(BOGOTA).toInstant();
        var p = ReglasSeguimiento.evaluar(EstadoSeguimiento.CONVERSANDO, ultimo, ultimo, null, HOY, 3, BOGOTA);
        assertThat(p).isPresent();
        assertThat(p.get().diasSinContacto()).isEqualTo(3);
    }

    @Test
    void laProximaFechaEsLaDelAsesorOElUltimoContactoMasElPlazo() {
        assertThat(ReglasSeguimiento.proximaFecha(EstadoSeguimiento.CONVERSANDO, hace(1), hace(9), null, 3, BOGOTA))
                .contains(HOY.plusDays(2));
        assertThat(ReglasSeguimiento.proximaFecha(EstadoSeguimiento.CONVERSANDO, hace(1), hace(9), HOY.plusDays(7), 3,
                BOGOTA)).contains(HOY.plusDays(7));
        assertThat(ReglasSeguimiento.proximaFecha(EstadoSeguimiento.COMPRADO, hace(1), hace(9), null, 3, BOGOTA))
                .isEmpty();
    }
}
