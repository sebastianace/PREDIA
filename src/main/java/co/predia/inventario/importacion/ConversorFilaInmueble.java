package co.predia.inventario.importacion;

import co.predia.inventario.EstadoInmueble;
import co.predia.inventario.Operacion;
import co.predia.inventario.SolicitudInmueble;
import co.predia.inventario.TipoInmueble;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Convierte una fila de la hoja (celdas ya leídas) en un {@link SolicitudInmueble} o en una lista de errores en español
 * con el nombre de la columna. Lógica pura. Reconoce los nombres de columna habituales (alcobas = habitaciones, ph =
 * propiedad horizontal…) sin importar tildes ni mayúsculas, y los precios como los escribe un asesor ($300.000.000).
 */
public final class ConversorFilaInmueble {

    private ConversorFilaInmueble() {
    }

    /** Columna canónica → nombres con los que se la puede encontrar (ya normalizados). */
    private static final Map<String, Set<String>> ALIAS = new LinkedHashMap<>();

    static {
        ALIAS.put("codigo", Set.of("codigo", "cod", "referencia", "ref"));
        ALIAS.put("titulo", Set.of("titulo", "nombre"));
        ALIAS.put("tipo", Set.of("tipo", "tipo_de_inmueble", "tipo_inmueble"));
        ALIAS.put("operacion", Set.of("operacion", "negocio"));
        ALIAS.put("direccion", Set.of("direccion"));
        ALIAS.put("barrio", Set.of("barrio", "sector"));
        ALIAS.put("ciudad", Set.of("ciudad", "municipio"));
        ALIAS.put("estrato", Set.of("estrato"));
        ALIAS.put("area_m2", Set.of("area_m2", "area", "m2", "metros", "area_construida"));
        ALIAS.put("habitaciones", Set.of("habitaciones", "alcobas", "cuartos"));
        ALIAS.put("banos", Set.of("banos", "bano"));
        ALIAS.put("parqueaderos", Set.of("parqueaderos", "parqueadero", "garajes", "garaje"));
        ALIAS.put("acepta_mascotas", Set.of("acepta_mascotas", "mascotas"));
        ALIAS.put("administracion", Set.of("administracion", "valor_administracion"));
        ALIAS.put("precio", Set.of("precio", "precio_venta", "canon", "canon_arriendo", "valor"));
        ALIAS.put("es_vis", Set.of("es_vis", "vis"));
        ALIAS.put("propiedad_horizontal", Set.of("propiedad_horizontal", "ph"));
        ALIAS.put("descripcion", Set.of("descripcion", "detalle", "observaciones"));
        ALIAS.put("estado", Set.of("estado"));
    }

    /** Columnas sin las que no se puede importar. La ciudad, el estado y lo demás tienen un valor por defecto. */
    public static final List<String> OBLIGATORIAS =
            List.of("codigo", "titulo", "tipo", "operacion", "direccion", "barrio", "area_m2", "precio");

    public static final List<String> COLUMNAS = List.copyOf(ALIAS.keySet());

    public record Resultado(SolicitudInmueble solicitud, List<String> errores) {
        public boolean valida() {
            return errores.isEmpty();
        }
    }

    public static String normalizarEncabezado(String h) {
        String sinTildes = Normalizer.normalize(h == null ? "" : h, Normalizer.Form.NFKD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }

    /** Posición de cada columna canónica en el encabezado; las que no están no aparecen en el mapa. */
    public static Map<String, Integer> indexar(List<String> encabezado) {
        Map<String, Integer> indice = new LinkedHashMap<>();
        for (int i = 0; i < encabezado.size(); i++) {
            String n = normalizarEncabezado(encabezado.get(i));
            for (var e : ALIAS.entrySet()) {
                if (e.getValue().contains(n) && !indice.containsKey(e.getKey())) {
                    indice.put(e.getKey(), i);
                }
            }
        }
        return indice;
    }

    public static List<String> columnasQueFaltan(Map<String, Integer> indice) {
        return OBLIGATORIAS.stream().filter(c -> !indice.containsKey(c)).toList();
    }

    public static Resultado convertir(List<String> celdas, Map<String, Integer> indice, String ciudadPorDefecto) {
        List<String> errores = new ArrayList<>();
        java.util.function.Function<String, String> dato = col -> {
            Integer i = indice.get(col);
            return i == null || i >= celdas.size() ? "" : celdas.get(i).strip();
        };

        String codigo = obligatorio(dato, "codigo", 30, errores);
        String titulo = obligatorio(dato, "titulo", 150, errores);
        String direccion = obligatorio(dato, "direccion", 200, errores);
        String barrio = obligatorio(dato, "barrio", 100, errores);
        String ciudad = dato.apply("ciudad").isEmpty() ? ciudadPorDefecto : dato.apply("ciudad");
        if (ciudad != null && ciudad.length() > 100) errores.add("ciudad: es demasiado larga (máximo 100 caracteres).");

        TipoInmueble tipo = enumeracion(dato.apply("tipo"), "tipo", TipoInmueble.class, errores, true, null);
        Operacion operacion = enumeracion(dato.apply("operacion"), "operacion", Operacion.class, errores, true, null);
        EstadoInmueble estado = enumeracion(dato.apply("estado"), "estado", EstadoInmueble.class, errores, false,
                EstadoInmueble.DISPONIBLE);

        Integer estrato = entero(dato.apply("estrato"), "estrato", 1, 6, errores, false, null);
        BigDecimal area = dinero(dato.apply("area_m2"), "area_m2", errores, true);
        if (area != null && area.compareTo(BigDecimal.ONE) < 0) errores.add("area_m2: debe ser al menos 1.");
        Integer habitaciones = entero(dato.apply("habitaciones"), "habitaciones", 0, 30, errores, false, 0);
        Integer banos = entero(dato.apply("banos"), "banos", 0, 30, errores, false, 0);
        Integer parqueaderos = entero(dato.apply("parqueaderos"), "parqueaderos", 0, 30, errores, false, 0);
        BigDecimal administracion = dinero(dato.apply("administracion"), "administracion", errores, false);
        BigDecimal precio = dinero(dato.apply("precio"), "precio", errores, true);
        if (precio != null && precio.compareTo(BigDecimal.ONE) < 0) errores.add("precio: debe ser mayor a cero.");
        String descripcion = dato.apply("descripcion");
        if (descripcion.length() > 4000) errores.add("descripcion: es demasiado larga (máximo 4000 caracteres).");

        boolean mascotas = logico(dato.apply("acepta_mascotas"), "acepta_mascotas", errores, false);
        boolean vis = logico(dato.apply("es_vis"), "es_vis", errores, false);
        boolean ph = logico(dato.apply("propiedad_horizontal"), "propiedad_horizontal", errores, true);

        if (!errores.isEmpty()) {
            return new Resultado(null, List.copyOf(errores));
        }
        return new Resultado(new SolicitudInmueble(codigo, titulo, tipo, direccion, barrio, ciudad, estrato, area,
                habitaciones, banos, parqueaderos, mascotas, administracion, operacion,
                operacion == Operacion.VENTA ? precio : null, operacion == Operacion.ARRIENDO ? precio : null, vis, ph,
                descripcion, estado), List.of());
    }

    private static String obligatorio(java.util.function.Function<String, String> dato, String col, int max, List<String> errores) {
        String v = dato.apply(col);
        if (v.isEmpty()) {
            errores.add(col + ": falta este dato.");
        } else if (v.length() > max) {
            errores.add(col + ": es demasiado largo (máximo " + max + " caracteres).");
        }
        return v;
    }

    private static <E extends Enum<E>> E enumeracion(String valor, String col, Class<E> tipo, List<String> errores,
                                                     boolean obligatorio, E porDefecto) {
        if (valor.isEmpty()) {
            if (obligatorio) errores.add(col + ": falta este dato.");
            return porDefecto;
        }
        String n = normalizarEncabezado(valor);
        for (E e : tipo.getEnumConstants()) {
            String nombre = e.name().toLowerCase(Locale.ROOT);
            if (nombre.equals(n) || singlePlural(nombre).equals(n)) return e;
        }
        // Formas habituales: «apto», «apartamento», «arrendado»/«arriendo», «venta»/«vendido».
        if (tipo == TipoInmueble.class && (n.equals("apto") || n.equals("apartaestudio"))) return tipo.cast(TipoInmueble.APARTAMENTO);
        if (tipo == Operacion.class && (n.equals("arrendar") || n.equals("alquiler"))) return tipo.cast(Operacion.ARRIENDO);
        if (tipo == Operacion.class && n.equals("vender")) return tipo.cast(Operacion.VENTA);
        errores.add(col + ": «" + valor + "» no es válido. Usa: " + opciones(tipo) + ".");
        return porDefecto;
    }

    private static String singlePlural(String s) {
        return s + "s";
    }

    private static <E extends Enum<E>> String opciones(Class<E> tipo) {
        List<String> nombres = new ArrayList<>();
        for (E e : tipo.getEnumConstants()) nombres.add(e.name().toLowerCase(Locale.ROOT));
        return String.join(", ", nombres);
    }

    private static Integer entero(String valor, String col, int min, int max, List<String> errores, boolean obligatorio, Integer porDefecto) {
        if (valor.isEmpty()) {
            if (obligatorio) errores.add(col + ": falta este dato.");
            return porDefecto;
        }
        BigDecimal n = numero(valor);
        if (n == null || n.stripTrailingZeros().scale() > 0) {
            errores.add(col + ": «" + valor + "» no es un número entero.");
            return porDefecto;
        }
        int v = n.intValue();
        if (v < min || v > max) {
            errores.add(col + ": debe estar entre " + min + " y " + max + ".");
            return porDefecto;
        }
        return v;
    }

    private static BigDecimal dinero(String valor, String col, List<String> errores, boolean obligatorio) {
        if (valor.isEmpty()) {
            if (obligatorio) errores.add(col + ": falta este dato.");
            return null;
        }
        BigDecimal n = numero(valor);
        if (n == null) {
            errores.add(col + ": «" + valor + "» no es un número.");
            return null;
        }
        if (n.signum() < 0) {
            errores.add(col + ": no puede ser negativo.");
            return null;
        }
        return n;
    }

    private static boolean logico(String valor, String col, List<String> errores, boolean porDefecto) {
        if (valor.isEmpty()) return porDefecto;
        String n = normalizarEncabezado(valor);
        if (Set.of("si", "s", "true", "1", "x", "yes", "y").contains(n)) return true;
        if (Set.of("no", "n", "false", "0").contains(n)) return false;
        errores.add(col + ": «" + valor + "» no es sí ni no.");
        return porDefecto;
    }

    private static final Pattern MILES_PUNTO = Pattern.compile("^\\d{1,3}(\\.\\d{3})+$");
    private static final Pattern MILES_COMA = Pattern.compile("^\\d{1,3}(,\\d{3})+$");

    /**
     * Números como los escribe un asesor: «$300.000.000», «300000000», «300,000,000», «1.250,50» o «1,250.50».
     * Un solo separador seguido de exactamente tres dígitos se toma como miles; en otro caso, como decimal.
     */
    static BigDecimal numero(String texto) {
        String t = texto.replaceAll("[\\s$]|COP|cop", "");
        if (t.isEmpty()) return null;
        try {
            if (t.contains(".") && t.contains(",")) {
                boolean decimalEsComa = t.lastIndexOf(',') > t.lastIndexOf('.');
                t = decimalEsComa ? t.replace(".", "").replace(',', '.') : t.replace(",", "");
            } else if (MILES_PUNTO.matcher(t).matches()) {
                t = t.replace(".", "");
            } else if (MILES_COMA.matcher(t).matches()) {
                t = t.replace(",", "");
            } else {
                t = t.replace(',', '.');
            }
            return new BigDecimal(t);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
