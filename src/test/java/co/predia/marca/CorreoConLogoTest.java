package co.predia.marca;

import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CorreoConLogoTest {

    private static byte[] logo() throws Exception {
        var o = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(120, 40, BufferedImage.TYPE_INT_ARGB), "png", o);
        return o.toByteArray();
    }

    private static ServicioMarca.IdentidadCorreo identidad(byte[] logo) {
        return new ServicioMarca.IdentidadCorreo("Helen Rodríguez", "Asesora Inmobiliaria", "#155e96", "#237fc0",
                "311 877 7719", "helen@prueba.test", null, null, logo, true, "\n\n--\nHelen Rodríguez");
    }

    private static final EnviadorCorreo.Mensaje MENSAJE = new EnviadorCorreo.Mensaje("no-responder@predia.test",
            "asesor@prueba.test", "vendedor@prueba.test", "Documentos de su venta",
            "Hola Marta:\n\nAbra este enlace: https://predia.test/x?a=1&b=2.\n\nGracias");

    @Test
    void sinMarcaSaleEnTextoPlano() {
        JavaMailSender correo = mock(JavaMailSender.class);
        ServicioMarca marcas = mock(ServicioMarca.class);
        when(marcas.identidadCorreo(1L)).thenReturn(Optional.empty());

        new EnviadorCorreo(correo, marcas).enviar(1L, MENSAJE);

        var c = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(correo).send(c.capture());
        assertThat(c.getValue().getText()).isEqualTo(MENSAJE.cuerpo());
        assertThat(c.getValue().getReplyTo()).isEqualTo("asesor@prueba.test");
    }

    @Test
    void conMarcaSinLogoSoloAgregaLaFirma() {
        JavaMailSender correo = mock(JavaMailSender.class);
        ServicioMarca marcas = mock(ServicioMarca.class);
        when(marcas.identidadCorreo(1L)).thenReturn(Optional.of(identidad(null)));

        new EnviadorCorreo(correo, marcas).enviar(1L, MENSAJE);

        var c = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(correo).send(c.capture());
        assertThat(c.getValue().getText()).endsWith("--\nHelen Rodríguez");
    }

    @Test
    void conLogoSaleHtmlConElLogoIncrustadoYLaVersionEnTexto() throws Exception {
        JavaMailSenderImpl real = new JavaMailSenderImpl();
        JavaMailSender correo = mock(JavaMailSender.class);
        when(correo.createMimeMessage()).thenAnswer(i -> real.createMimeMessage());
        ServicioMarca marcas = mock(ServicioMarca.class);
        when(marcas.identidadCorreo(1L)).thenReturn(Optional.of(identidad(logo())));

        new EnviadorCorreo(correo, marcas).enviar(1L, MENSAJE);

        var c = ArgumentCaptor.forClass(MimeMessage.class);
        verify(correo).send(c.capture());
        MimeMessage mime = c.getValue();
        mime.saveChanges();
        assertThat(mime.getSubject()).isEqualTo("Documentos de su venta");
        assertThat(mime.getReplyTo()[0].toString()).contains("asesor@prueba.test");

        List<Part> partes = new ArrayList<>();
        recorrer(mime, partes);
        String html = null, texto = null;
        boolean logoIncrustado = false;
        for (Part p : partes) {
            if (p.isMimeType("text/html")) html = (String) p.getContent();
            else if (p.isMimeType("text/plain")) texto = (String) p.getContent();
            else if (p.isMimeType("image/png")) {
                logoIncrustado = true;
                assertThat(((jakarta.mail.internet.MimeBodyPart) p).getContentID()).isEqualTo("<logo>");
            }
        }
        assertThat(logoIncrustado).isTrue();
        assertThat(html).contains("cid:logo").contains("Helen Rodríguez").contains("Asesora Inmobiliaria")
                .contains("WhatsApp 311 877 7719")
                // El enlace queda completo, con el & escapado, y sin el punto final.
                .contains("<a href=\"https://predia.test/x?a=1&amp;b=2\"");
        assertThat(texto).contains("Hola Marta").contains("https://predia.test/x?a=1&b=2.").contains("--\nHelen Rodríguez");
    }

    private static void recorrer(Part parte, List<Part> hojas) throws Exception {
        if (parte.isMimeType("multipart/*")) {
            Multipart m = (Multipart) parte.getContent();
            for (int i = 0; i < m.getCount(); i++) recorrer(m.getBodyPart(i), hojas);
        } else {
            hojas.add(parte);
        }
    }

    @Test
    void elHtmlEscapaTodoLoQueEscribeLaPersonaYSoloEnlazaHttp() {
        var id = new ServicioMarca.IdentidadCorreo("A&B <i>", null, "#155e96", "#237fc0", null, null, null, null,
                new byte[]{1}, false, "");
        String html = CorreoHtml.construir(id, "<script>alert(1)</script>\n\njavascript:alert(2) y http://ok.test/a");
        assertThat(html).doesNotContain("<script>").contains("&lt;script&gt;").contains("A&amp;B &lt;i&gt;")
                .doesNotContain("href=\"javascript").contains("<a href=\"http://ok.test/a\"");
        // Logo con fondo propio: franja blanca; sin ella (logo en blanco), franja del color de la marca.
        assertThat(html).contains("background:#ffffff");
        var enBlanco = new ServicioMarca.IdentidadCorreo("X", null, "#155e96", "#237fc0", null, null, null, null,
                new byte[]{1}, true, "");
        assertThat(CorreoHtml.construir(enBlanco, "hola")).contains("background:#155e96");
    }

    @Test
    void elLogoTransparenteSePasaABlancoConservandoLaTransparencia() throws Exception {
        var img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(5, 5, 0xFF237FC0);
        var o = new ByteArrayOutputStream();
        ImageIO.write(img, "png", o);
        var blanco = ImageIO.read(new java.io.ByteArrayInputStream(ProcesadorLogo.enBlanco(o.toByteArray())));
        assertThat(blanco.getRGB(5, 5)).isEqualTo(0xFFFFFFFF);
        assertThat(blanco.getRGB(0, 0) >>> 24).isZero();
    }
}
