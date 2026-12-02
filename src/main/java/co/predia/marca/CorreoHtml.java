package co.predia.marca;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * El cuerpo HTML de un correo con la identidad de la inmobiliaria: franja con el logo arriba, el texto tal cual lo escribió
 * quien lo envía y los datos de contacto al pie. Todo el texto se escapa (nadie puede meter HTML por el cuerpo) y solo
 * las direcciones http(s) se vuelven enlaces. El logo va como imagen incrustada ({@code cid:logo}), no como enlace externo.
 */
public final class CorreoHtml {

    public static final String CID_LOGO = "logo";
    private static final Pattern ENLACE = Pattern.compile("https?://[^\\s<]+");

    private CorreoHtml() {
    }

    public static String construir(ServicioMarca.IdentidadCorreo id, String cuerpo) {
        String franja = id.logoEnBlanco() ? id.colorOscuro() : "#ffffff";
        StringBuilder h = new StringBuilder(2048);
        h.append("<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"UTF-8\"></head>")
                .append("<body style=\"margin:0;padding:0;background:#f4f5f7;\">")
                .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background:#f4f5f7;padding:24px 0;\"><tr><td align=\"center\">")
                .append("<table role=\"presentation\" width=\"600\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:600px;width:100%;background:#ffffff;border-radius:8px;overflow:hidden;font-family:Arial,Helvetica,sans-serif;color:#1f2933;\">");
        h.append("<tr><td style=\"background:").append(franja).append(";padding:20px 28px;border-bottom:4px solid ")
                .append(id.colorAccion()).append(";\">")
                .append("<img src=\"cid:").append(CID_LOGO).append("\" alt=\"").append(escapar(id.nombre()))
                .append("\" style=\"display:block;max-height:56px;max-width:240px;height:auto;width:auto;border:0;\"></td></tr>");
        h.append("<tr><td style=\"padding:28px;font-size:15px;line-height:1.6;\">").append(parrafos(cuerpo)).append("</td></tr>");
        h.append("<tr><td style=\"padding:18px 28px;border-top:1px solid #e3e7ec;font-size:13px;line-height:1.6;color:#52606d;\">")
                .append("<strong style=\"color:#1f2933;\">").append(escapar(id.nombre())).append("</strong>");
        if (hay(id.subtitulo())) h.append(" · ").append(escapar(id.subtitulo()));
        if (hay(id.whatsapp())) h.append("<br>WhatsApp ").append(escapar(id.whatsapp()));
        if (hay(id.correo())) h.append("<br>").append(escapar(id.correo()));
        if (hay(id.sitioWeb())) h.append("<br>").append(enlazar(escapar(id.sitioWeb())));
        if (hay(id.instagram())) h.append("<br>Instagram ").append(escapar(id.instagram()));
        h.append("</td></tr></table></td></tr></table></body></html>");
        return h.toString();
    }

    /** Párrafos separados por línea en blanco; los saltos de línea simples se respetan. */
    static String parrafos(String cuerpo) {
        StringBuilder s = new StringBuilder();
        for (String p : cuerpo.strip().split("\\R{2,}")) {
            if (p.isBlank()) continue;
            s.append("<p style=\"margin:0 0 14px 0;\">")
                    .append(enlazar(escapar(p.strip())).replaceAll("\\R", "<br>")).append("</p>");
        }
        return s.toString();
    }

    static String escapar(String t) {
        if (t == null) return "";
        return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    /** Recibe texto ya escapado: solo envuelve las direcciones http(s) (sin la puntuación final). */
    static String enlazar(String escapado) {
        Matcher m = ENLACE.matcher(escapado);
        StringBuilder s = new StringBuilder();
        while (m.find()) {
            String url = m.group();
            String cola = "";
            while (!url.isEmpty() && ".,;:)!?".indexOf(url.charAt(url.length() - 1)) >= 0) {
                cola = url.charAt(url.length() - 1) + cola;
                url = url.substring(0, url.length() - 1);
            }
            m.appendReplacement(s, Matcher.quoteReplacement("<a href=\"" + url + "\" style=\"color:#1a66b0;\">" + url + "</a>" + cola));
        }
        m.appendTail(s);
        return s.toString();
    }

    private static boolean hay(String v) {
        return v != null && !v.isBlank();
    }
}
