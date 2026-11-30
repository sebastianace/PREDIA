package co.predia.marca;

import co.predia.comun.web.ReglaNegocioException;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Prepara el ícono de una inmobiliaria: lee la imagen (PNG, JPG o GIF; nunca SVG), la centra en un cuadrado sin deformarla
 * y la entrega en dos tamaños (192 y 512 píxeles), que son los que piden los navegadores y los celulares. Al volver a
 * codificarla se descarta cualquier dato extra del archivo original.
 */
public final class ProcesadorIcono {

    static final int LADO_MINIMO = 96;
    public static final int[] LADOS = {192, 512};

    private ProcesadorIcono() {
    }

    public record Icono(byte[] png192, byte[] png512, String version) {
    }

    public static Icono procesar(byte[] original) {
        if (original == null || original.length == 0) {
            throw new ReglaNegocioException("El archivo del ícono está vacío.");
        }
        if (original.length > ProcesadorLogo.MAXIMO_BYTES) {
            throw new ReglaNegocioException("El ícono pesa demasiado (máximo 2 MB). Exporta una versión más liviana.");
        }
        BufferedImage imagen = ProcesadorLogo.aArgb(ProcesadorLogo.leer(original));
        if (Math.min(imagen.getWidth(), imagen.getHeight()) < LADO_MINIMO) {
            throw new ReglaNegocioException("El ícono es demasiado pequeño. Usa una imagen de al menos 192 × 192 píxeles.");
        }
        byte[] pequeno = ProcesadorLogo.codificar(enCuadrado(imagen, LADOS[0]));
        byte[] grande = ProcesadorLogo.codificar(enCuadrado(imagen, LADOS[1]));
        return new Icono(pequeno, grande, ProcesadorLogo.huella(grande));
    }

    /** Ajusta la imagen entera (sin recortar ni estirar) dentro de un cuadrado transparente del lado pedido. */
    static BufferedImage enCuadrado(BufferedImage img, int lado) {
        double factor = Math.min((double) lado / img.getWidth(), (double) lado / img.getHeight());
        int ancho = Math.max(1, (int) Math.round(img.getWidth() * factor));
        int alto = Math.max(1, (int) Math.round(img.getHeight() * factor));
        BufferedImage destino = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = destino.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(img, (lado - ancho) / 2, (lado - alto) / 2, ancho, alto, null);
        g.dispose();
        return destino;
    }
}
