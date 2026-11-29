package co.predia.inventario.importacion;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lee un CSV como lo guarda Excel: con BOM o sin él, separado por «;» (Excel en español), «,» o tabulador, con campos
 * entre comillas (que pueden traer el separador, comillas dobles escapadas y saltos de línea). Lógica pura.
 */
public final class LectorCsv {

    private LectorCsv() {
    }

    /** UTF-8 si el archivo lo es; si no, Windows-1252, que es lo que guarda Excel como «CSV (delimitado por comas)». */
    public static String decodificar(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            return new String(bytes, java.nio.charset.Charset.forName("windows-1252"));
        }
    }

    /** Filas de celdas (la primera es el encabezado). Las filas totalmente vacías se descartan. */
    public static List<List<String>> leer(String texto) {
        String limpio = texto.startsWith("﻿") ? texto.substring(1) : texto;
        char separador = detectarSeparador(limpio);
        List<List<String>> filas = new ArrayList<>();
        List<String> fila = new ArrayList<>();
        StringBuilder celda = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < limpio.length(); i++) {
            char c = limpio.charAt(i);
            if (entreComillas) {
                if (c == '"') {
                    if (i + 1 < limpio.length() && limpio.charAt(i + 1) == '"') {
                        celda.append('"');
                        i++;
                    } else {
                        entreComillas = false;
                    }
                } else {
                    celda.append(c);
                }
            } else if (c == '"') {
                entreComillas = true;
            } else if (c == separador) {
                fila.add(celda.toString().strip());
                celda.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < limpio.length() && limpio.charAt(i + 1) == '\n') {
                    i++;
                }
                cerrarFila(filas, fila, celda);
                fila = new ArrayList<>();
            } else {
                celda.append(c);
            }
        }
        cerrarFila(filas, fila, celda);
        return filas;
    }

    private static void cerrarFila(List<List<String>> filas, List<String> fila, StringBuilder celda) {
        fila.add(celda.toString().strip());
        celda.setLength(0);
        if (fila.stream().anyMatch(c -> !c.isEmpty())) {
            filas.add(fila);
        }
    }

    /** El separador que más aparece en la primera línea, fuera de comillas. */
    static char detectarSeparador(String texto) {
        int ptoComa = 0, comas = 0, tabs = 0;
        boolean comillas = false;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '"') {
                comillas = !comillas;
            } else if (!comillas) {
                if (c == '\n' || c == '\r') {
                    break;
                }
                if (c == ';') ptoComa++;
                else if (c == ',') comas++;
                else if (c == '\t') tabs++;
            }
        }
        if (ptoComa >= comas && ptoComa >= tabs && ptoComa > 0) return ';';
        if (tabs > comas) return '\t';
        return ',';
    }
}
