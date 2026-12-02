package co.predia.inventario.importacion;

import co.predia.comun.web.ReglaNegocioException;
import co.predia.inmobiliaria.InmobiliariaRepository;
import co.predia.inventario.Inmueble;
import co.predia.inventario.InmuebleRepository;
import co.predia.inventario.InmuebleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Importa el inventario desde una hoja de Excel guardada como CSV. Primero se revisa todo (vista previa, sin guardar nada);
 * al confirmar se importa TODO o NADA: si una sola fila tiene un error no se guarda ninguna, para no dejar el inventario a medias.
 */
@Service
public class ServicioImportacionInmuebles {

    public static final int MAXIMO_FILAS = 1000;
    public static final int MAXIMO_BYTES = 2 * 1024 * 1024;

    private final InmuebleRepository inmuebles;
    private final InmuebleService inmuebleService;
    private final InmobiliariaRepository inmobiliarias;

    public ServicioImportacionInmuebles(InmuebleRepository inmuebles, InmuebleService inmuebleService,
                                        InmobiliariaRepository inmobiliarias) {
        this.inmuebles = inmuebles;
        this.inmuebleService = inmuebleService;
        this.inmobiliarias = inmobiliarias;
    }

    public record FilaReporte(int numero, String codigo, String titulo, List<String> errores) {
    }

    public record Reporte(int totalFilas, int validas, int conErrores, boolean importado, int creados,
                          List<FilaReporte> filas) {
    }

    /** {@code numero} de cada fila es el de la hoja (la primera fila de datos es la 2, porque la 1 es el encabezado). */
    @Transactional
    public Reporte procesar(Long inmobiliariaId, byte[] archivo, boolean confirmar) {
        if (archivo == null || archivo.length == 0) {
            throw new ReglaNegocioException("El archivo está vacío.");
        }
        if (archivo.length > MAXIMO_BYTES) {
            throw new ReglaNegocioException("El archivo es demasiado grande (máximo 2 MB).");
        }
        if (archivo.length > 4 && archivo[0] == 'P' && archivo[1] == 'K') {
            throw new ReglaNegocioException("Ese archivo es un Excel (.xlsx). En Excel usa «Guardar como» y elige «CSV UTF-8 "
                    + "(delimitado por comas)»; después súbelo aquí.");
        }
        List<List<String>> hoja = LectorCsv.leer(LectorCsv.decodificar(archivo));
        if (hoja.size() < 2) {
            throw new ReglaNegocioException("El archivo no tiene filas de inmuebles: la primera fila es el encabezado y debe "
                    + "haber al menos un inmueble debajo.");
        }
        Map<String, Integer> indice = ConversorFilaInmueble.indexar(hoja.get(0));
        List<String> faltan = ConversorFilaInmueble.columnasQueFaltan(indice);
        if (!faltan.isEmpty()) {
            throw new ReglaNegocioException("Faltan columnas obligatorias: " + String.join(", ", faltan)
                    + ". Descarga la plantilla para ver cómo deben llamarse.");
        }
        if (hoja.size() - 1 > MAXIMO_FILAS) {
            throw new ReglaNegocioException("El archivo tiene más de " + MAXIMO_FILAS + " inmuebles. Divídelo en partes.");
        }

        String ciudad = inmobiliarias.findById(inmobiliariaId).map(i -> i.getCiudad()).orElse("Bucaramanga");
        Set<String> codigosExistentes = inmuebles.findByInmobiliariaIdOrderByTituloAsc(inmobiliariaId).stream()
                .map(i -> i.getCodigo().toLowerCase()).collect(Collectors.toSet());
        Set<String> codigosVistos = new HashSet<>();

        List<FilaReporte> filas = new ArrayList<>();
        List<Inmueble> aCrear = new ArrayList<>();
        int validas = 0;
        for (int i = 1; i < hoja.size(); i++) {
            var r = ConversorFilaInmueble.convertir(hoja.get(i), indice, ciudad);
            List<String> errores = new ArrayList<>(r.errores());
            String codigo = valor(hoja.get(i), indice, "codigo");
            if (r.valida()) {
                String clave = codigo.toLowerCase();
                if (codigosExistentes.contains(clave)) {
                    errores.add("codigo: «" + codigo + "» ya existe en tu inventario.");
                } else if (!codigosVistos.add(clave)) {
                    errores.add("codigo: «" + codigo + "» está repetido en el archivo.");
                }
            }
            if (errores.isEmpty()) {
                validas++;
                aCrear.add(inmuebleService.armar(inmobiliariaId, r.solicitud()));
            }
            filas.add(new FilaReporte(i + 1, codigo, valor(hoja.get(i), indice, "titulo"), List.copyOf(errores)));
        }

        int conErrores = filas.size() - validas;
        if (!confirmar) {
            return new Reporte(filas.size(), validas, conErrores, false, 0, filas);
        }
        if (conErrores > 0) {
            throw new ReglaNegocioException("No se importó nada: " + conErrores + (conErrores == 1 ? " fila tiene" : " filas tienen")
                    + " errores. Corrígelos en la hoja y vuelve a subirla.");
        }
        inmuebles.saveAll(aCrear);
        return new Reporte(filas.size(), validas, 0, true, aCrear.size(), filas);
    }

    private static String valor(List<String> celdas, Map<String, Integer> indice, String columna) {
        Integer i = indice.get(columna);
        return i == null || i >= celdas.size() ? "" : celdas.get(i);
    }

    /** La plantilla que se descarga: con BOM y «;» para que Excel en español la abra en columnas y con las tildes bien. */
    public static String plantilla() {
        return "﻿" + String.join(";", List.of("codigo", "titulo", "tipo", "operacion", "direccion", "barrio", "ciudad",
                "estrato", "area_m2", "habitaciones", "banos", "parqueaderos", "acepta_mascotas", "administracion", "precio",
                "es_vis", "propiedad_horizontal", "estado", "descripcion")) + "\r\n"
                + "APT-101;Apto Cabecera;apartamento;venta;Calle 48 # 35-40 Apto 702;Cabecera;Bucaramanga;5;78;3;2;1;si;350000;$300.000.000;no;si;disponible;Apartamento exterior con balcón, cerca de comercio.\r\n"
                + "CAS-102;Casa Lagos II;casa;arriendo;Carrera 9 # 4-20;Lagos II;Floridablanca;4;120;4;3;2;si;0;$2.800.000;no;no;disponible;Casa de dos pisos con patio.\r\n";
    }
}
