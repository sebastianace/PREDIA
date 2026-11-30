package co.predia.marca;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Único lugar por donde Predia envía correos a personas. Pone la identidad de la inmobiliaria: si tiene marca, el texto
 * lleva su firma; si además subió un logo, el correo sale con el logo arriba (HTML con el logo incrustado y, por si el
 * lector no muestra HTML, la misma versión en texto). Sin marca sale como siempre, en texto plano.
 * Lanza excepción si el servidor de correo falla: cada quien decide cómo avisar.
 */
@Component
public class EnviadorCorreo {

    public record Mensaje(String de, String responderA, String para, String asunto, String cuerpo) {
    }

    private final JavaMailSender correo;
    private final ServicioMarca marcas;

    public EnviadorCorreo(JavaMailSender correo, ServicioMarca marcas) {
        this.correo = correo;
        this.marcas = marcas;
    }

    public void enviar(Long inmobiliariaId, Mensaje m) {
        Optional<ServicioMarca.IdentidadCorreo> identidad = marcas.identidadCorreo(inmobiliariaId);
        if (identidad.isPresent() && identidad.get().logoPng() != null) {
            correo.send(conLogo(m, identidad.get()));
            return;
        }
        SimpleMailMessage s = new SimpleMailMessage();
        s.setFrom(m.de());
        if (m.responderA() != null) s.setReplyTo(m.responderA());
        s.setTo(m.para());
        s.setSubject(m.asunto());
        s.setText(m.cuerpo() + identidad.map(ServicioMarca.IdentidadCorreo::firmaTexto).orElse(""));
        correo.send(s);
    }

    MimeMessage conLogo(Mensaje m, ServicioMarca.IdentidadCorreo id) {
        try {
            MimeMessage mime = correo.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(mime, true, "UTF-8");
            h.setFrom(m.de());
            if (m.responderA() != null) h.setReplyTo(m.responderA());
            h.setTo(m.para());
            h.setSubject(m.asunto());
            h.setText(m.cuerpo() + id.firmaTexto(), CorreoHtml.construir(id, m.cuerpo()));
            // El logo se agrega después del texto: así queda dentro de la parte HTML y se ve incrustado, no como adjunto.
            h.addInline(CorreoHtml.CID_LOGO, new ByteArrayResource(id.logoPng()), "image/png");
            return mime;
        } catch (MessagingException e) {
            throw new IllegalStateException("No se pudo armar el correo.", e);
        }
    }
}
