package co.predia.marca;

import co.predia.comun.web.ReglaNegocioException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Iterator;

/**
 * Prepara el logo de una inmobiliaria: lo lee como imagen (PNG, JPG o GIF; <b>no SVG</b>, que puede llevar código), lo
 * recorta a su contenido, lo reduce si es muy grande y lo vuelve a guardar como PNG. Al volver a codificarlo se descarta
 * cualquier dato extra del archivo original. Dice si el logo tiene fondo transparente: solo así se puede mostrar en blanco
 * sobre una franja de color.
 */
public final class ProcesadorLogo {

    public static final int MAXIMO_BYTES = 2 * 1024 * 1024;
    static final long MAXIMO_PIXELES = 25_000_000L;
    static final int ANCHO_MAXIMO = 800;
    static final int ALTO_MAXIMO = 300;
    static final int LADO_MINIMO = 40;

    private ProcesadorLogo() {
    }

    public record Logo(byte[] png, int ancho, int alto, boolean transparente, String version) {
    }

    public static Logo procesar(byte[] original) {
        if (original == null || original.length == 0) {
            throw new ReglaNegocioException("El archivo del logo está vacío.");
        }
        if (original.length > MAXIMO_BYTES) {
            throw new ReglaNegocioException("El logo pesa demasiado (máximo 2 MB). Exporta una versión más liviana.");
        }
        BufferedImage leida = leer(original);
        BufferedImage argb = aArgb(leida);
        boolean transparente = tieneTransparencia(argb);
        BufferedImage recortada = transparente ? recortar(argb) : argb;
        BufferedImage ajustada = reducir(recortada);
        if (ajustada.getWidth() < LADO_MINIMO || ajustada.getHeight() < LADO_MINIMO / 2) {
            throw new ReglaNegocioException("El logo es demasiado pequeño. Usa una imagen de al menos 200 píxeles de ancho.");
        }
        byte[] png = codificar(ajustada);
        return new Logo(png, ajustada.getWidth(), ajustada.getHeight(), transparente, huella(png));
    }

    static BufferedImage leer(byte[] bytes) {
        try (ImageInputStream flujo = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> lectores = ImageIO.getImageReaders(flujo);
            if (!lectores.hasNext()) {
                throw invalido();
            }
            ImageReader lector = lectores.next();
            try {
                lector.setInput(flujo, true, true);
                if ((long) lector.getWidth(0) * lector.getHeight(0) > MAXIMO_PIXELES) {
                    throw new ReglaNegocioException("El logo es demasiado grande en píxeles. Reduce su tamaño.");
                }
                BufferedImage imagen = lector.read(0);
                if (imagen == null) {
                    throw invalido();
                }
                return imagen;
            } finally {
                lector.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof ReglaNegocioException r) {
                throw r;
            }
            throw invalido();
        }
    }

    static ReglaNegocioException invalido() {
        return new ReglaNegocioException("No se pudo leer el logo. Sube un PNG (mejor con fondo transparente), JPG o GIF.");
    }

    static BufferedImage aArgb(BufferedImage origen) {
        BufferedImage destino = new BufferedImage(origen.getWidth(), origen.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = destino.createGraphics();
        g.drawImage(origen, 0, 0, null);
        g.dispose();
        return destino;
    }

    /** Transparente si al menos el 2 % de los píxeles no es opaco: un solo píxel suelto no cuenta. */
    static boolean tieneTransparencia(BufferedImage img) {
        long traslucidos = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) < 250) {
                    traslucidos++;
                }
            }
        }
        return traslucidos * 50 >= (long) img.getWidth() * img.getHeight();
    }

    /** Quita los márgenes vacíos, para que dos logos del mismo tamaño en la hoja se vean del mismo tamaño. */
    static BufferedImage recortar(BufferedImage img) {
        int minX = img.getWidth(), minY = img.getHeight(), maxX = -1, maxY = -1;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) > 8) {
                    minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y); maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            throw new ReglaNegocioException("El logo está vacío: todo su contenido es transparente.");
        }
        return img.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    /** El mismo logo en blanco puro (conserva la transparencia): es como se ve sobre una franja de color, también en el correo. */
    public static byte[] enBlanco(byte[] png) {
        BufferedImage img = aArgb(leer(png));
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                img.setRGB(x, y, (img.getRGB(x, y) & 0xFF000000) | 0x00FFFFFF);
            }
        }
        return codificar(img);
    }

    static BufferedImage reducir(BufferedImage img) {
        double factor = Math.min(1.0, Math.min((double) ANCHO_MAXIMO / img.getWidth(), (double) ALTO_MAXIMO / img.getHeight()));
        if (factor >= 1.0) {
            // getSubimage comparte datos con la imagen original: se copia para no arrastrarla entera.
            BufferedImage copia = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = copia.createGraphics();
            g.drawImage(img, 0, 0, null);
            g.dispose();
            return copia;
        }
        int ancho = Math.max(1, (int) Math.round(img.getWidth() * factor));
        int alto = Math.max(1, (int) Math.round(img.getHeight() * factor));
        BufferedImage destino = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = destino.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(img, 0, 0, ancho, alto, null);
        g.dispose();
        return destino;
    }

    static byte[] codificar(BufferedImage img) {
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw invalido();
        }
    }

    static String huella(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
