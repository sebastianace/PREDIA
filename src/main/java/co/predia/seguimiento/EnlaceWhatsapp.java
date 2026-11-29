package co.predia.seguimiento;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Arma el enlace «wa.me» que abre el chat de WhatsApp con el mensaje ya escrito. Predia no envía nada: el asesor toca
 * «Enviar» desde su propio número. Solo se aceptan celulares colombianos (10 dígitos que empiezan por 3, con o sin
 * el 57); otro formato devuelve null y la interfaz ofrece copiar el texto.
 */
public final class EnlaceWhatsapp {

    private EnlaceWhatsapp() {
    }

    /** El número en formato internacional sin «+» (573001234567), o null si no es un celular colombiano. */
    public static String normalizar(String telefono) {
        if (telefono == null) {
            return null;
        }
        String digitos = telefono.replaceAll("\\D", "");
        if (digitos.length() == 10 && digitos.startsWith("3")) {
            return "57" + digitos;
        }
        if (digitos.length() == 12 && digitos.startsWith("573")) {
            return digitos;
        }
        return null;
    }

    public static String construir(String telefono, String texto) {
        String numero = normalizar(telefono);
        if (numero == null) {
            return null;
        }
        String codificado = URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20");
        return "https://wa.me/" + numero + "?text=" + codificado;
    }
}
