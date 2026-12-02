package co.predia.inventario.importacion;

import org.junit.jupiter.api.Test;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LectorCsvTest {

    @Test
    void leeUnCsvSeparadoPorComas() {
        assertThat(LectorCsv.leer("a,b,c\n1,2,3\n")).containsExactly(List.of("a", "b", "c"), List.of("1", "2", "3"));
    }

    @Test
    void detectaElPuntoYComaQueUsaExcelEnEspanol() {
        // Con «;» las comas dentro de un precio no son separadores.
        assertThat(LectorCsv.leer("codigo;precio\nA1;300.000,50\n")).containsExactly(List.of("codigo", "precio"), List.of("A1", "300.000,50"));
    }

    @Test
    void detectaTabuladores() {
        assertThat(LectorCsv.leer("a\tb\n1\t2")).containsExactly(List.of("a", "b"), List.of("1", "2"));
    }

    @Test
    void ignoraElBomYLosSaltosDeLineaDeWindows() {
        assertThat(LectorCsv.leer("﻿a;b\r\n1;2\r\n")).containsExactly(List.of("a", "b"), List.of("1", "2"));
    }

    @Test
    void respetaLasComillasConSeparadoresComillasDoblesYSaltosDeLinea() {
        String csv = "titulo;descripcion\n\"Apto, con \"\"vista\"\"\";\"Línea 1\nLínea 2; fin\"\n";
        var filas = LectorCsv.leer(csv);
        assertThat(filas).hasSize(2);
        assertThat(filas.get(1)).containsExactly("Apto, con \"vista\"", "Línea 1\nLínea 2; fin");
    }

    @Test
    void descartaLasFilasVaciasPeroConservaLasCeldasVaciasDeUnaFilaConDatos() {
        var filas = LectorCsv.leer("a;b;c\n;;\n1;;3\n\n");
        assertThat(filas).containsExactly(List.of("a", "b", "c"), List.of("1", "", "3"));
    }

    @Test
    void quitaLosEspaciosDeLasCeldas() {
        assertThat(LectorCsv.leer("a;b\n  1 ;  2")).containsExactly(List.of("a", "b"), List.of("1", "2"));
    }

    @Test
    void decodificaUtf8YCaeAWindows1252ConLasTildesIntactas() {
        String texto = "Cañaveral;Habitación";
        assertThat(LectorCsv.decodificar(texto.getBytes(StandardCharsets.UTF_8))).isEqualTo(texto);
        // Excel en Windows guarda «CSV» en Windows-1252: esos bytes no son UTF-8 válido.
        assertThat(LectorCsv.decodificar(texto.getBytes(Charset.forName("windows-1252")))).isEqualTo(texto);
    }

    @Test
    void unArchivoVacioNoTieneFilas() {
        assertThat(LectorCsv.leer("")).isEmpty();
        assertThat(LectorCsv.leer("\n\n")).isEmpty();
    }
}
