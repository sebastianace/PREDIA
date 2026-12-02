package co.predia.inventario.importacion;

import co.predia.inventario.EstadoInmueble;
import co.predia.inventario.Operacion;
import co.predia.inventario.TipoInmueble;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ConversorFilaInmuebleTest {

    private static final List<String> ENCABEZADO = List.of("Código", "Título", "Tipo", "Operación", "Dirección", "Barrio",
            "Área (m²)", "Alcobas", "Baños", "Garajes", "Precio", "Mascotas", "PH", "Estado");

    private static ConversorFilaInmueble.Resultado convertir(String... celdas) {
        Map<String, Integer> indice = ConversorFilaInmueble.indexar(ENCABEZADO);
        return ConversorFilaInmueble.convertir(List.of(celdas), indice, "Bucaramanga");
    }

    private static final String[] BUENA = {"APT-1", "Apto Cabecera", "Apartamento", "Venta", "Calle 48 # 35-40", "Cabecera",
            "78", "3", "2", "1", "$300.000.000", "sí", "sí", "Disponible"};

    @Test
    void reconoceLosNombresDeColumnaSinImportarTildesNiSinonimos() {
        var indice = ConversorFilaInmueble.indexar(ENCABEZADO);
        assertThat(indice).containsKeys("codigo", "titulo", "tipo", "operacion", "direccion", "barrio", "area_m2",
                "habitaciones", "banos", "parqueaderos", "precio", "acepta_mascotas", "propiedad_horizontal", "estado");
        assertThat(ConversorFilaInmueble.columnasQueFaltan(indice)).isEmpty();
    }

    @Test
    void avisaQueColumnasObligatoriasFaltan() {
        var indice = ConversorFilaInmueble.indexar(List.of("codigo", "titulo", "barrio"));
        assertThat(ConversorFilaInmueble.columnasQueFaltan(indice)).containsExactly("tipo", "operacion", "direccion", "area_m2", "precio");
    }

    @Test
    void convierteUnaFilaCorrecta() {
        var r = convertir(BUENA);
        assertThat(r.valida()).isTrue();
        var s = r.solicitud();
        assertThat(s.codigo()).isEqualTo("APT-1");
        assertThat(s.tipo()).isEqualTo(TipoInmueble.APARTAMENTO);
        assertThat(s.operacion()).isEqualTo(Operacion.VENTA);
        assertThat(s.precioVenta()).isEqualByComparingTo("300000000");
        assertThat(s.canonArriendo()).isNull();
        assertThat(s.habitaciones()).isEqualTo(3);
        assertThat(s.aceptaMascotas()).isTrue();
        assertThat(s.propiedadHorizontal()).isTrue();
        assertThat(s.estado()).isEqualTo(EstadoInmueble.DISPONIBLE);
        assertThat(s.ciudad()).as("sin columna de ciudad se usa la de la inmobiliaria").isEqualTo("Bucaramanga");
    }

    @Test
    void elPrecioDeUnArriendoVaAlCanon() {
        String[] c = BUENA.clone();
        c[3] = "arriendo";
        c[10] = "1.800.000";
        var s = convertir(c).solicitud();
        assertThat(s.canonArriendo()).isEqualByComparingTo("1800000");
        assertThat(s.precioVenta()).isNull();
    }

    @Test
    void entiendeLosPreciosComoLosEscribeUnAsesor() {
        assertThat(ConversorFilaInmueble.numero("$300.000.000")).isEqualByComparingTo("300000000");
        assertThat(ConversorFilaInmueble.numero("300000000")).isEqualByComparingTo("300000000");
        assertThat(ConversorFilaInmueble.numero("300,000,000")).isEqualByComparingTo("300000000");
        assertThat(ConversorFilaInmueble.numero("$ 1.250.000 COP")).isEqualByComparingTo("1250000");
        assertThat(ConversorFilaInmueble.numero("1.250,50")).isEqualByComparingTo("1250.50");
        assertThat(ConversorFilaInmueble.numero("1,250.50")).isEqualByComparingTo("1250.50");
        assertThat(ConversorFilaInmueble.numero("78,5")).isEqualByComparingTo("78.5");
        assertThat(ConversorFilaInmueble.numero("78.5")).isEqualByComparingTo("78.5");
        assertThat(ConversorFilaInmueble.numero("mucho")).isNull();
        assertThat(ConversorFilaInmueble.numero("")).isNull();
    }

    @Test
    void losOpcionalesVacíosTomanSuValorPorDefecto() {
        String[] c = BUENA.clone();
        c[7] = ""; c[8] = ""; c[9] = ""; c[11] = ""; c[12] = ""; c[13] = "";
        var s = convertir(c).solicitud();
        assertThat(s.habitaciones()).isZero();
        assertThat(s.banos()).isZero();
        assertThat(s.parqueaderos()).isZero();
        assertThat(s.aceptaMascotas()).isFalse();
        assertThat(s.propiedadHorizontal()).as("por defecto es propiedad horizontal, como en el formulario").isTrue();
        assertThat(s.estado()).isEqualTo(EstadoInmueble.DISPONIBLE);
    }

    @Test
    void juntaTodosLosErroresDeLaFilaConElNombreDeLaColumna() {
        String[] c = BUENA.clone();
        c[0] = ""; c[2] = "castillo"; c[3] = "regalo"; c[6] = "x"; c[7] = "99"; c[10] = "-5"; c[11] = "quizá";
        var r = convertir(c);
        assertThat(r.valida()).isFalse();
        assertThat(r.errores()).anyMatch(e -> e.startsWith("codigo: falta"))
                .anyMatch(e -> e.startsWith("tipo: «castillo»") && e.contains("apartamento, casa"))
                .anyMatch(e -> e.startsWith("operacion: «regalo»") && e.contains("venta, arriendo"))
                .anyMatch(e -> e.startsWith("area_m2"))
                .anyMatch(e -> e.startsWith("habitaciones: debe estar entre 0 y 30"))
                .anyMatch(e -> e.startsWith("precio"))
                .anyMatch(e -> e.startsWith("acepta_mascotas"));
    }

    @Test
    void aceptaVariantesDeTipoYOperacion() {
        String[] c = BUENA.clone();
        c[2] = "Apto"; c[3] = "Arrendar";
        var s = convertir(c).solicitud();
        assertThat(s.tipo()).isEqualTo(TipoInmueble.APARTAMENTO);
        assertThat(s.operacion()).isEqualTo(Operacion.ARRIENDO);
        c[2] = "CASAS"; c[3] = "VENTA";
        assertThat(convertir(c).solicitud().tipo()).isEqualTo(TipoInmueble.CASA);
    }

    @Test
    void rechazaTextosMasLargosQueLaBaseDeDatos() {
        String[] c = BUENA.clone();
        c[0] = "X".repeat(31);
        assertThat(convertir(c).errores()).anyMatch(e -> e.startsWith("codigo: es demasiado largo"));
    }

    @Test
    void elEstratoFueraDeRangoSeRechaza() {
        var indice = ConversorFilaInmueble.indexar(List.of("codigo", "titulo", "tipo", "operacion", "direccion", "barrio", "area", "precio", "estrato"));
        var r = ConversorFilaInmueble.convertir(List.of("A", "T", "casa", "venta", "d", "b", "50", "1000", "9"), indice, "X");
        assertThat(r.errores()).anyMatch(e -> e.startsWith("estrato: debe estar entre 1 y 6"));
    }
}
