package co.predia.inventario.publicacion;

import co.predia.inventario.EstadoInmueble;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Cuándo un inmueble tiene anuncios que corregir. Lógica pura en Java:
 * <ul>
 *   <li><b>RETIRAR:</b> el inmueble ya no está disponible (vendido, separado o arrendado) y sigue publicado en algún canal.</li>
 *   <li><b>PRECIO_VIEJO:</b> el inmueble está disponible y algún anuncio muestra un precio distinto al actual.</li>
 * </ul>
 * Si se dan las dos, manda RETIRAR: no tiene sentido corregir el precio de algo que no se puede ofrecer.
 */
public final class ReglasAnuncios {

    private ReglasAnuncios() {
    }

    public enum Alerta { RETIRAR, PRECIO_VIEJO }

    public static Optional<Alerta> evaluar(EstadoInmueble estado, BigDecimal precioActual, List<BigDecimal> preciosPublicados) {
        if (preciosPublicados.isEmpty()) {
            return Optional.empty();
        }
        if (estado != EstadoInmueble.DISPONIBLE) {
            return Optional.of(Alerta.RETIRAR);
        }
        boolean viejo = preciosPublicados.stream().anyMatch(p -> desactualizado(p, precioActual));
        return viejo ? Optional.of(Alerta.PRECIO_VIEJO) : Optional.empty();
    }

    /** Se compara el valor y no la escala: 300000000 y 300000000.00 son el mismo precio. */
    public static boolean desactualizado(BigDecimal precioPublicado, BigDecimal precioActual) {
        return precioPublicado != null && precioActual != null && precioPublicado.compareTo(precioActual) != 0;
    }
}
