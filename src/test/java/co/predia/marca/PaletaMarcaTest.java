package co.predia.marca;

import co.predia.comun.web.ReglaNegocioException;
import co.predia.marca.PaletaMarca.Paleta;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaletaMarcaTest {

    private static void assertLegible(Paleta p, String contexto) {
        assertThat(PaletaMarca.contraste("#ffffff", p.oscuro())).as(contexto + " blanco/oscuro").isGreaterThanOrEqualTo(PaletaMarca.CONTRASTE_OSCURO);
        assertThat(PaletaMarca.contraste("#ffffff", p.accion())).as(contexto + " blanco/acción").isGreaterThanOrEqualTo(PaletaMarca.CONTRASTE_ACCION);
        assertThat(PaletaMarca.contraste(p.accion(), p.suave())).as(contexto + " acción/suave").isGreaterThanOrEqualTo(PaletaMarca.CONTRASTE_ACCION_SOBRE_SUAVE);
        assertThat(PaletaMarca.contraste(p.trazo(), p.oscuro())).as(contexto + " trazo/oscuro").isGreaterThanOrEqualTo(PaletaMarca.CONTRASTE_TRAZO_SOBRE_OSCURO);
    }

    @Test
    void elAzulDeHelenRodriguezDaUnaPaletaLegibleYConservaSuColor() {
        var r = PaletaMarca.derivar("#237FC0");
        assertThat(r.paleta().marca()).isEqualTo("#237fc0");
        assertLegible(r.paleta(), "Helen");
        // El azul de la tarjeta, usado tal cual con letra blanca, queda justo por debajo del mínimo.
        assertThat(PaletaMarca.contraste("#ffffff", "#237fc0")).isBetween(4.2, 4.4);
        assertThat(r.avisos()).anyMatch(a -> a.contains("4,3:1") && a.contains("más oscuros"));
        // Los tonos derivados siguen siendo azules (mismo matiz), no un gris.
        int[] oscuro = PaletaMarca.rgb(r.paleta().oscuro());
        assertThat(oscuro[2]).isGreaterThan(oscuro[0]);
    }

    @Test
    void elAzulDePrusiaDePrediaYaEsLegibleYNoAvisa() {
        var r = PaletaMarca.derivar("#0c2f73");
        assertLegible(r.paleta(), "Predia");
        assertThat(r.avisos()).isEmpty();
        assertThat(r.paleta().oscuro()).as("un color ya oscuro no se toca").isEqualTo("#0c2f73");
    }

    @Test
    void esDeterministaYNoDistingueMayusculas() {
        assertThat(PaletaMarca.derivar("#237FC0")).isEqualTo(PaletaMarca.derivar("#237fc0"));
    }

    @Test
    void sieneLegibleConCualquierColorDeUnBarridoAmplio() {
        for (int matiz = 0; matiz < 360; matiz += 10) {
            for (double sat : new double[]{0.0, 0.2, 0.6, 1.0}) {
                for (double lum : new double[]{0.1, 0.3, 0.5, 0.7, 0.9, 0.97}) {
                    String hex = PaletaMarca.hex(PaletaMarca.hsl(matiz, sat, lum));
                    assertLegible(PaletaMarca.derivar(hex).paleta(), hex);
                }
            }
        }
    }

    @Test
    void avisaSiElColorEsMuyClaroOCasiGris() {
        assertThat(PaletaMarca.derivar("#f5e663").avisos()).anyMatch(a -> a.contains("muy claro"));
        assertThat(PaletaMarca.derivar("#808080").avisos()).anyMatch(a -> a.contains("casi gris"));
    }

    @Test
    void rechazaUnColorMalEscrito() {
        for (String malo : new String[]{null, "", "237FC0", "#237FC", "#237FC00", "#23GFC0", "azul"}) {
            assertThatThrownBy(() -> PaletaMarca.derivar(malo)).as("«%s»", malo).isInstanceOf(ReglaNegocioException.class);
        }
    }

    @Test
    void laConversionDeColorEsReversible() {
        for (String hex : new String[]{"#237fc0", "#0c2f73", "#c8102e", "#000000", "#ffffff", "#808080"}) {
            var hsl = PaletaMarca.aHsl(PaletaMarca.rgb(hex));
            assertThat(PaletaMarca.hex(PaletaMarca.hsl(hsl[0], hsl[1], hsl[2]))).isEqualTo(hex);
        }
    }
}
