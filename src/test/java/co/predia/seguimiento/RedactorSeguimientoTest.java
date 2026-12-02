package co.predia.seguimiento;

import co.predia.cierre.recordatorios.OrigenTexto;
import co.predia.cierre.recordatorios.ValidadorTextoRecordatorio;
import co.predia.inventario.EstadoInmueble;
import co.predia.inventario.Inmueble;
import co.predia.inventario.Operacion;
import co.predia.inventario.TipoInmueble;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RedactorSeguimientoTest {

    private static SugeridorInmuebles.Sugerencia sugerencia(long id, String codigo, String titulo, String barrio,
                                                            int habitaciones, String precio) {
        Inmueble i = new Inmueble(1L, codigo, titulo, TipoInmueble.APARTAMENTO, Operacion.VENTA);
        ReflectionTestUtils.setField(i, "id", id);
        i.setBarrio(barrio);
        i.setCiudad("Bucaramanga");
        i.setHabitaciones((short) habitaciones);
        i.setAreaM2(new BigDecimal("78.00"));
        i.setPrecioVenta(new BigDecimal(precio));
        i.setEstado(EstadoInmueble.DISPONIBLE);
        return new SugeridorInmuebles.Sugerencia(i, List.of("Disponible"));
    }

    private static RedactorSeguimiento.Entrada entrada(List<SugeridorInmuebles.Sugerencia> s) {
        return new RedactorSeguimiento.Entrada("Lucía", "Marta", "Altos Inmobiliaria", null, s);
    }

    @Test
    void laPlantillaNombraCadaInmuebleConSuPrecioReal() {
        var e = entrada(List.of(sugerencia(1, "APT-1102", "Apto 1102 Cabecera", "Cabecera", 3, "265000000"),
                sugerencia(2, "CAS-41", "Casa 41 Cañaveral", "Cañaveral", 4, "278000000")));
        var b = RedactorSeguimiento.plantilla(e);
        assertThat(b.origen()).isEqualTo(OrigenTexto.PLANTILLA);
        assertThat(b.texto()).contains("Hola Lucía").contains("Apto 1102 Cabecera").contains("$265.000.000")
                .contains("Casa 41 Cañaveral").contains("$278.000.000").contains("Marta");
    }

    @Test
    void laPlantillaPasaSuPropiaValidacion() {
        var e = entrada(List.of(sugerencia(1, "APT-1102", "Apto 1102 Cabecera", "Cabecera", 3, "265000000")));
        var b = RedactorSeguimiento.plantilla(e);
        var r = ValidadorTextoRecordatorio.validar(b.texto(), RedactorSeguimiento.pedidos(e), List.of(),
                RedactorSeguimiento.numerosPermitidos(e));
        // El «1» de «una opción» no es un dígito: la plantilla no agrega números que no salgan de la lista.
        assertThat(r.problemas()).isEmpty();
    }

    @Test
    void unMensajeConUnPrecioInventadoNoPasaLaValidacion() {
        var e = entrada(List.of(sugerencia(1, "APT-1102", "Apto 1102 Cabecera", "Cabecera", 3, "265000000")));
        String malo = "Hola Lucía, te cuento del Apto 1102 Cabecera, que está en $250.000.000. Marta";
        var r = ValidadorTextoRecordatorio.validar(malo, RedactorSeguimiento.pedidos(e), List.of(),
                RedactorSeguimiento.numerosPermitidos(e));
        assertThat(r.esValido()).isFalse();
        assertThat(r.problemas()).anyMatch(p -> p.contains("250"));
    }

    @Test
    void unMensajeQueOlvidaUnInmuebleNoPasaLaValidacion() {
        var e = entrada(List.of(sugerencia(1, "APT-1102", "Apto 1102 Cabecera", "Cabecera", 3, "265000000"),
                sugerencia(2, "CAS-41", "Casa 41 Cañaveral", "Cañaveral", 4, "278000000")));
        String incompleto = "Hola Lucía, te cuento del Apto 1102 Cabecera, $265.000.000. Marta";
        var r = ValidadorTextoRecordatorio.validar(incompleto, RedactorSeguimiento.pedidos(e), List.of(),
                RedactorSeguimiento.numerosPermitidos(e));
        assertThat(r.esValido()).isFalse();
    }

    @Test
    void sinInmueblesElMensajeNoOfreceNadaYPreguntaSiSigueBuscando() {
        var b = RedactorSeguimiento.plantilla(entrada(List.of()));
        assertThat(b.texto()).contains("sigues buscando").doesNotContain("•");
    }
}
