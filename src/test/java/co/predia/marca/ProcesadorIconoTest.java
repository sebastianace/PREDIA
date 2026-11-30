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

class ProcesadorIconoTest {

    private static byte[] png(int ancho, int alto) throws Exception {
        var img = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x23, 0x7f, 0xc0));
        g.fillRect(0, 0, ancho, alto);
        g.dispose();
        var o = new ByteArrayOutputStream();
        ImageIO.write(img, "png", o);
        return o.toByteArray();
    }

    private static BufferedImage leer(byte[] png) throws Exception {
        return ImageIO.read(new ByteArrayInputStream(png));
    }

    @Test
    void entregaLosDosTamanosCuadrados() throws Exception {
        var icono = ProcesadorIcono.procesar(png(512, 512));
        assertThat(leer(icono.png192()).getWidth()).isEqualTo(192);
        assertThat(leer(icono.png192()).getHeight()).isEqualTo(192);
        assertThat(leer(icono.png512()).getWidth()).isEqualTo(512);
        assertThat(icono.version()).hasSize(16);
    }

    @Test
    void unaImagenNoCuadradaSeCentraSinDeformarlaNiRecortarla() throws Exception {
        var icono = ProcesadorIcono.procesar(png(400, 200));
        BufferedImage img = leer(icono.png192());
        assertThat(img.getWidth()).isEqualTo(192);
        // Arriba y abajo queda transparente; el centro conserva el color.
        assertThat(img.getRGB(96, 5) >>> 24).isZero();
        assertThat(img.getRGB(96, 96) >>> 24).isEqualTo(255);
        assertThat(img.getRGB(2, 96) >>> 24).isEqualTo(255);
    }

    @Test
    void rechazaLoVacioLoMuyPequenoYLoQueNoEsImagen() {
        assertThatThrownBy(() -> ProcesadorIcono.procesar(new byte[0])).isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> ProcesadorIcono.procesar(png(50, 50))).isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("pequeño");
        assertThatThrownBy(() -> ProcesadorIcono.procesar("<svg onload=alert(1)/>".getBytes()))
                .isInstanceOf(ReglaNegocioException.class);
    }
}
