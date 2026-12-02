package co.predia.seguimiento;

import co.predia.inventario.EstadoInmueble;
import co.predia.inventario.Inmueble;
import co.predia.inventario.Operacion;
import co.predia.inventario.TipoInmueble;
import co.predia.seguimiento.SugeridorInmuebles.Criterios;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SugeridorInmueblesTest {

    private static long siguiente = 1;

    private static Inmueble venta(String codigo, String barrio, int habitaciones, String precio, EstadoInmueble estado) {
        Inmueble i = new Inmueble(1L, codigo, "Apto " + codigo, TipoInmueble.APARTAMENTO, Operacion.VENTA);
        ReflectionTestUtils.setField(i, "id", siguiente++);
        i.setBarrio(barrio);
        i.setCiudad("Bucaramanga");
        i.setHabitaciones((short) habitaciones);
        i.setPrecioVenta(new BigDecimal(precio));
        i.setEstado(estado);
        return i;
    }

    private static Criterios compra(String tope, int habitaciones, List<String> zonas, Set<Long> ofrecidos) {
        return new Criterios(Operacion.VENTA, new BigDecimal(tope), habitaciones, zonas, ofrecidos);
    }

    @Test
    void nuncaOfreceUnInmuebleVendidoOSeparado() {
        var vendido = venta("V1", "Cabecera", 3, "200000000", EstadoInmueble.VENDIDO);
        var separado = venta("S1", "Cabecera", 3, "200000000", EstadoInmueble.SEPARADO);
        var libre = venta("L1", "Cabecera", 3, "200000000", EstadoInmueble.DISPONIBLE);
        var r = SugeridorInmuebles.elegir(List.of(vendido, separado, libre), compra("280000000", 0, List.of(), Set.of()));
        assertThat(r).extracting(s -> s.inmueble().getCodigo()).containsExactly("L1");
    }

    @Test
    void respetaElTopeLasHabitacionesYLaZona() {
        var caro = venta("C1", "Cabecera", 3, "290000000", EstadoInmueble.DISPONIBLE);
        var pequeno = venta("P1", "Cabecera", 2, "200000000", EstadoInmueble.DISPONIBLE);
        var otraZona = venta("Z1", "Provenza", 3, "200000000", EstadoInmueble.DISPONIBLE);
        var bueno = venta("B1", "Cabecera del Llano", 3, "265000000", EstadoInmueble.DISPONIBLE);
        var r = SugeridorInmuebles.elegir(List.of(caro, pequeno, otraZona, bueno),
                compra("280000000", 3, List.of("cabecera"), Set.of()));
        assertThat(r).extracting(s -> s.inmueble().getCodigo()).containsExactly("B1");
        assertThat(r.get(0).razones()).anyMatch(x -> x.contains("$280.000.000")).anyMatch(x -> x.startsWith("En una zona"));
    }

    @Test
    void laZonaSeComparaSinTildesNiMayusculas() {
        var cana = venta("K1", "Cañaveral", 3, "250000000", EstadoInmueble.DISPONIBLE);
        var r = SugeridorInmuebles.elegir(List.of(cana), compra("280000000", 0, List.of("CAÑAVERAL"), Set.of()));
        assertThat(r).hasSize(1);
        var sinEne = SugeridorInmuebles.elegir(List.of(cana), compra("280000000", 0, List.of("canaveral"), Set.of()));
        assertThat(sinEne).as("quien escribe «canaveral» sin la ñ también encuentra Cañaveral").hasSize(1);
    }

    @Test
    void noRepiteLosQueYaSeLeOfrecieron() {
        var a = venta("A1", "Cabecera", 3, "200000000", EstadoInmueble.DISPONIBLE);
        var b = venta("A2", "Cabecera", 3, "210000000", EstadoInmueble.DISPONIBLE);
        var r = SugeridorInmuebles.elegir(List.of(a, b), compra("280000000", 0, List.of(), Set.of(a.getId())));
        assertThat(r).extracting(s -> s.inmueble().getCodigo()).containsExactly("A2");
    }

    @Test
    void ofreceComoMaximoTresPrimeroLosDeSuZonaYLuegoElMasEconomico() {
        var fuera = venta("F1", "Provenza", 3, "150000000", EstadoInmueble.DISPONIBLE);
        var z1 = venta("Z1", "Cabecera", 3, "270000000", EstadoInmueble.DISPONIBLE);
        var z2 = venta("Z2", "Cabecera", 3, "230000000", EstadoInmueble.DISPONIBLE);
        var z3 = venta("Z3", "Cabecera", 3, "250000000", EstadoInmueble.DISPONIBLE);
        var z4 = venta("Z4", "Cabecera", 3, "260000000", EstadoInmueble.DISPONIBLE);
        var r = SugeridorInmuebles.elegir(List.of(fuera, z1, z2, z3, z4),
                compra("280000000", 0, List.of(), Set.of()));
        // Sin zonas pedidas no hay preferencia de zona: el más económico primero.
        assertThat(r).extracting(s -> s.inmueble().getCodigo()).containsExactly("F1", "Z2", "Z3");
        var conZona = SugeridorInmuebles.elegir(List.of(fuera, z1, z2, z3, z4),
                compra("280000000", 0, List.of("Cabecera"), Set.of()));
        assertThat(conZona).extracting(s -> s.inmueble().getCodigo()).containsExactly("Z2", "Z3", "Z4");
    }

    @Test
    void sinTopeNoSugiereNada() {
        var a = venta("A1", "Cabecera", 3, "200000000", EstadoInmueble.DISPONIBLE);
        var r = SugeridorInmuebles.elegir(List.of(a), new Criterios(Operacion.VENTA, null, 0, List.of(), Set.of()));
        assertThat(r).isEmpty();
    }

    @Test
    void alQuePideArriendoSoloLeOfreceArriendos() {
        var venta = venta("V1", "Cabecera", 3, "200000000", EstadoInmueble.DISPONIBLE);
        Inmueble arriendo = new Inmueble(1L, "R1", "Apto R1", TipoInmueble.APARTAMENTO, Operacion.ARRIENDO);
        ReflectionTestUtils.setField(arriendo, "id", 99L);
        arriendo.setBarrio("Cabecera");
        arriendo.setCiudad("Bucaramanga");
        arriendo.setHabitaciones((short) 3);
        arriendo.setCanonArriendo(new BigDecimal("1800000"));
        arriendo.setEstado(EstadoInmueble.DISPONIBLE);
        var r = SugeridorInmuebles.elegir(List.of(venta, arriendo),
                new Criterios(Operacion.ARRIENDO, new BigDecimal("2000000"), 0, List.of(), Set.of()));
        assertThat(r).extracting(s -> s.inmueble().getCodigo()).containsExactly("R1");
    }
}
