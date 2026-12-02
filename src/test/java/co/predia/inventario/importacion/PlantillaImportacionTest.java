package co.predia.inventario.importacion;

import co.predia.inventario.Operacion;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** La plantilla que se descarga debe pasar su propio importador: si no, el primer intento de un cliente fallaría. */
class PlantillaImportacionTest {

    @Test
    void laPlantillaTieneTodasLasColumnasYSusEjemplosSonValidos() {
        var hoja = LectorCsv.leer(ServicioImportacionInmuebles.plantilla());
        var indice = ConversorFilaInmueble.indexar(hoja.get(0));

        assertThat(hoja.get(0)).containsExactlyInAnyOrderElementsOf(ConversorFilaInmueble.COLUMNAS);
        assertThat(ConversorFilaInmueble.columnasQueFaltan(indice)).isEmpty();
        assertThat(hoja).hasSize(3);

        var venta = ConversorFilaInmueble.convertir(hoja.get(1), indice, "Bucaramanga");
        var arriendo = ConversorFilaInmueble.convertir(hoja.get(2), indice, "Bucaramanga");
        assertThat(venta.errores()).isEmpty();
        assertThat(arriendo.errores()).isEmpty();
        assertThat(venta.solicitud().operacion()).isEqualTo(Operacion.VENTA);
        assertThat(venta.solicitud().precioVenta()).isEqualByComparingTo("300000000");
        assertThat(venta.solicitud().descripcion()).contains("balcón");
        assertThat(arriendo.solicitud().canonArriendo()).isEqualByComparingTo("2800000");
        assertThat(arriendo.solicitud().ciudad()).isEqualTo("Floridablanca");
    }

    @Test
    void empiezaConBomParaQueExcelRespeteLasTildes() {
        assertThat(ServicioImportacionInmuebles.plantilla()).startsWith("﻿");
    }
}
