package co.predia.seguimiento;

import co.predia.asistente.Formato;
import co.predia.inventario.EstadoInmueble;
import co.predia.inventario.Inmueble;
import co.predia.inventario.Operacion;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Elige con reglas en Java qué inmuebles le ofrecería el asesor a un cliente: solo DISPONIBLES, de la operación que
 * busca, dentro de lo que le alcanza, con las habitaciones y en las zonas que pidió, y sin repetir los que ya se le
 * ofrecieron. Cada uno trae las razones por las que encaja. La IA no interviene: solo redacta el mensaje después.
 */
public final class SugeridorInmuebles {

    public static final int MAXIMO = 3;

    private SugeridorInmuebles() {
    }

    /** {@code tope} es lo máximo que puede pagar (compra) o de canon (arriendo); null = no se pudo calcular. */
    public record Criterios(Operacion operacion, BigDecimal tope, int habitacionesMin, List<String> zonas,
                            Set<Long> yaOfrecidos) {
    }

    public record Sugerencia(Inmueble inmueble, List<String> razones) {
    }

    public static List<Sugerencia> elegir(List<Inmueble> inventario, Criterios c) {
        if (c.tope() == null) {
            return List.of();
        }
        List<Sugerencia> elegidos = new ArrayList<>();
        for (Inmueble i : inventario) {
            if (i.getEstado() != EstadoInmueble.DISPONIBLE || i.getOperacion() != c.operacion()
                    || c.yaOfrecidos().contains(i.getId())) {
                continue;
            }
            BigDecimal precio = i.precioReferencia();
            if (precio == null || precio.compareTo(c.tope()) > 0 || i.getHabitaciones() < c.habitacionesMin()) {
                continue;
            }
            List<String> razones = new ArrayList<>();
            razones.add("Disponible");
            razones.add((c.operacion() == Operacion.VENTA ? "Bajo lo que le alcanza (" : "Dentro de su canon máximo (")
                    + Formato.pesos(c.tope()) + ")");
            if (c.habitacionesMin() > 0) {
                razones.add("Tiene " + i.getHabitaciones() + " habitaciones (pidió " + c.habitacionesMin() + " o más)");
            }
            String zona = zonaQueCoincide(i, c.zonas());
            if (zona != null) {
                razones.add("En una zona que pidió (" + zona + ")");
            } else if (!c.zonas().isEmpty()) {
                continue;
            }
            elegidos.add(new Sugerencia(i, razones));
        }
        // Primero los de su zona; después el más económico: así el asesor ofrece primero lo más fácil de cerrar.
        elegidos.sort(Comparator.comparing((Sugerencia s) -> s.razones().stream().noneMatch(r -> r.startsWith("En una zona")))
                .thenComparing(s -> s.inmueble().precioReferencia()).thenComparing(s -> s.inmueble().getId()));
        return elegidos.size() > MAXIMO ? List.copyOf(elegidos.subList(0, MAXIMO)) : List.copyOf(elegidos);
    }

    private static String zonaQueCoincide(Inmueble i, List<String> zonas) {
        String barrio = normalizar(i.getBarrio());
        String ciudad = normalizar(i.getCiudad());
        for (String zona : zonas) {
            String z = normalizar(zona);
            if (z.isEmpty()) {
                continue;
            }
            if (barrio.contains(z) || z.contains(barrio) || ciudad.equals(z)) {
                return zona.strip();
            }
        }
        return null;
    }

    static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).strip();
    }
}
