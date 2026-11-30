package co.predia.marca;

import co.predia.comun.web.ReglaNegocioException;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProcesadorLogoTest {

    private static byte[] png(BufferedImage img) throws Exception {
        var o = new ByteArrayOutputStream();
        ImageIO.write(img, "png", o);
        return o.toByteArray();
    }

    /** Un logo azul en el centro de un lienzo transparente con márgenes. */
    private static BufferedImage conMargenes(int lienzoAncho, int lienzoAlto, int x, int y, int ancho, int alto) {
        var img = new BufferedImage(lienzoAncho, lienzoAlto, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x23, 0x7f, 0xc0));
        g.fillRect(x, y, ancho, alto);
        g.dispose();
        return img;
    }

    @Test
    void unLogoTransparenteSeRecortaASuContenido() throws Exception {
        var logo = ProcesadorLogo.procesar(png(conMargenes(600, 400, 100, 120, 300, 100)));
        assertThat(logo.transparente()).isTrue();
        assertThat(logo.ancho()).isEqualTo(300);
        assertThat(logo.alto()).isEqualTo(100);
        assertThat(logo.version()).hasSize(16);
    }

    @Test
    void unLogoConFondoOpacoSeMarcaComoNoTransparente() throws Exception {
        var img = new BufferedImage(400, 150, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 400, 150);
        g.dispose();
        var logo = ProcesadorLogo.procesar(png(img));
        assertThat(logo.transparente()).isFalse();
        assertThat(logo.ancho()).as("sin recorte: no se adivina el fondo").isEqualTo(400);
    }

    @Test
    void unLogoGrandeSeReduceSinDeformarse() throws Exception {
        var logo = ProcesadorLogo.procesar(png(conMargenes(2000, 1000, 0, 0, 2000, 1000)));
        assertThat(logo.ancho()).isLessThanOrEqualTo(ProcesadorLogo.ANCHO_MAXIMO);
        assertThat(logo.alto()).isLessThanOrEqualTo(ProcesadorLogo.ALTO_MAXIMO);
        assertThat((double) logo.ancho() / logo.alto()).isBetween(1.98, 2.02);
    }

    @Test
    void laSalidaSiempreEsUnPngValido() throws Exception {
        var logo = ProcesadorLogo.procesar(png(conMargenes(500, 200, 10, 10, 400, 150)));
        var leida = ImageIO.read(new ByteArrayInputStream(logo.png()));
        assertThat(leida).isNotNull();
        assertThat(leida.getWidth()).isEqualTo(logo.ancho());
        assertThat(logo.png()[1]).isEqualTo((byte) 'P');
    }

    @Test
    void elMismoLogoDaLaMismaVersionYUnoDistintoOtra() throws Exception {
        byte[] a = png(conMargenes(500, 200, 10, 10, 400, 150));
        byte[] b = png(conMargenes(500, 200, 10, 10, 300, 150));
        assertThat(ProcesadorLogo.procesar(a).version()).isEqualTo(ProcesadorLogo.procesar(a).version());
        assertThat(ProcesadorLogo.procesar(a).version()).isNotEqualTo(ProcesadorLogo.procesar(b).version());
    }

    @Test
    void rechazaSvgTextoYArchivosVaciosOGrandes() {
        byte[] svg = "<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>".getBytes();
        assertThatThrownBy(() -> ProcesadorLogo.procesar(svg)).isInstanceOf(ReglaNegocioException.class).hasMessageContaining("PNG");
        assertThatThrownBy(() -> ProcesadorLogo.procesar("hola".getBytes())).isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> ProcesadorLogo.procesar(new byte[0])).isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> ProcesadorLogo.procesar(new byte[ProcesadorLogo.MAXIMO_BYTES + 1]))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("2 MB");
    }

    @Test
    void rechazaUnLogoDemasiadoPequenoOTotalmenteTransparente() throws Exception {
        assertThatThrownBy(() -> ProcesadorLogo.procesar(png(conMargenes(500, 500, 10, 10, 20, 10))))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("pequeño");
        var vacio = new BufferedImage(300, 100, BufferedImage.TYPE_INT_ARGB);
        assertThatThrownBy(() -> ProcesadorLogo.procesar(png(vacio)))
                .isInstanceOf(ReglaNegocioException.class);
    }
}
