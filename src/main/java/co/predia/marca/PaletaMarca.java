package co.predia.marca;

import co.predia.comun.web.ReglaNegocioException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Deriva la paleta completa de una inmobiliaria a partir de UN color principal y garantiza que se lea bien (WCAG): el
 * texto blanco sobre el color oscuro y sobre el de acción pasa de 5:1, y el de acción sobre el fondo suave de 4,5:1.
 * El color principal sirve tal cual para el logo y las franjas; para menús y botones se usan tonos más oscuros del mismo
 * color. Lógica pura y determinista: el mismo color da siempre la misma paleta.
 */
public final class PaletaMarca {

    private static final Pattern HEX = Pattern.compile("^#[0-9a-fA-F]{6}$");

    public static final double CONTRASTE_OSCURO = 6.0;
    public static final double CONTRASTE_ACCION = 5.0;
    public static final double CONTRASTE_ACCION_SOBRE_SUAVE = 4.5;
    public static final double CONTRASTE_TRAZO_SOBRE_OSCURO = 4.5;

    private PaletaMarca() {
    }

    /** {@code oscuro}: menú y paneles con letra blanca. {@code accion}: botones y enlaces. {@code trazo}: texto claro sobre el oscuro. */
    public record Paleta(String marca, String oscuro, String accion, String accionHondo, String suave, String papel,
                         String trazo) {
    }

    public record Resultado(Paleta paleta, List<String> avisos) {
    }

    public static boolean esHexValido(String hex) {
        return hex != null && HEX.matcher(hex).matches();
    }

    public static Resultado derivar(String hexPrincipal) {
        if (!esHexValido(hexPrincipal)) {
            throw new ReglaNegocioException("El color debe escribirse como #RRGGBB, por ejemplo #237FC0.");
        }
        String marca = hexPrincipal.toLowerCase(Locale.ROOT);
        double[] hsl = aHsl(rgb(marca));
        double h = hsl[0], s = hsl[1], l = hsl[2];

        String suave = hex(hsl(h, Math.min(s, 0.75), 0.92));
        String papel = hex(hsl(h, Math.min(s, 0.55), 0.97));

        double lo = l;
        String oscuro = marca;
        while (contraste("#ffffff", oscuro) < CONTRASTE_OSCURO && lo > 0.04) {
            lo -= 0.01;
            oscuro = hex(hsl(h, s, lo));
        }
        double la = l;
        String accion = marca;
        while ((contraste("#ffffff", accion) < CONTRASTE_ACCION || contraste(accion, suave) < CONTRASTE_ACCION_SOBRE_SUAVE)
                && la > 0.04) {
            la -= 0.01;
            accion = hex(hsl(h, s, la));
        }
        String accionHondo = hex(hsl(h, s, Math.max(0.04, aHsl(rgb(accion))[2] - 0.07)));
        double lt = 0.70;
        String trazo = hex(hsl(h, Math.min(s, 0.75), lt));
        while (contraste(trazo, oscuro) < CONTRASTE_TRAZO_SOBRE_OSCURO && lt < 0.97) {
            lt += 0.01;
            trazo = hex(hsl(h, Math.min(s, 0.75), lt));
        }

        List<String> avisos = new ArrayList<>();
        if (contraste("#ffffff", marca) < 3.0) {
            avisos.add("Ese color es muy claro: un logo blanco sobre una franja de ese color casi no se vería. Elige uno más oscuro.");
        } else if (contraste("#ffffff", marca) < 4.5) {
            avisos.add("Con letra blanca, ese color queda en %s:1 (el mínimo para leer bien es 4,5:1). Por eso los menús y "
                    .formatted(String.format(Locale.forLanguageTag("es-CO"), "%.1f", contraste("#ffffff", marca)))
                    + "los botones usan tonos más oscuros del mismo color; el color elegido se usa en el logo y las franjas.");
        }
        if (s < 0.08) {
            avisos.add("Ese color es casi gris: los botones y las etiquetas se verán apagados.");
        }
        return new Resultado(new Paleta(marca, oscuro, accion, accionHondo, suave, papel, trazo), List.copyOf(avisos));
    }

    // ---------- Color ----------

    /** Contraste WCAG entre dos colores «#rrggbb», de 1 a 21. */
    public static double contraste(String a, String b) {
        double la = luminancia(rgb(a)), lb = luminancia(rgb(b));
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminancia(int[] c) {
        double[] v = new double[3];
        for (int i = 0; i < 3; i++) {
            double x = c[i] / 255.0;
            v[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    static int[] rgb(String hex) {
        return new int[]{Integer.parseInt(hex.substring(1, 3), 16), Integer.parseInt(hex.substring(3, 5), 16),
                Integer.parseInt(hex.substring(5, 7), 16)};
    }

    static String hex(int[] c) {
        return String.format("#%02x%02x%02x", c[0], c[1], c[2]);
    }

    /** [matiz 0-360, saturación 0-1, luminosidad 0-1]. */
    static double[] aHsl(int[] c) {
        double r = c[0] / 255.0, g = c[1] / 255.0, b = c[2] / 255.0;
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        double l = (max + min) / 2, h = 0, s = 0;
        double d = max - min;
        if (d > 0) {
            s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
            if (max == r) h = ((g - b) / d + (g < b ? 6 : 0));
            else if (max == g) h = (b - r) / d + 2;
            else h = (r - g) / d + 4;
            h *= 60;
        }
        return new double[]{h, s, l};
    }

    static int[] hsl(double h, double s, double l) {
        double c = (1 - Math.abs(2 * l - 1)) * s;
        double hp = (h % 360) / 60.0;
        double x = c * (1 - Math.abs(hp % 2 - 1));
        double r = 0, g = 0, b = 0;
        if (hp < 1) { r = c; g = x; }
        else if (hp < 2) { r = x; g = c; }
        else if (hp < 3) { g = c; b = x; }
        else if (hp < 4) { g = x; b = c; }
        else if (hp < 5) { r = x; b = c; }
        else { r = c; b = x; }
        double m = l - c / 2;
        return new int[]{(int) Math.round((r + m) * 255), (int) Math.round((g + m) * 255), (int) Math.round((b + m) * 255)};
    }
}
