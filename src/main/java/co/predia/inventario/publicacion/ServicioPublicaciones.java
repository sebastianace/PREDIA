package co.predia.inventario.publicacion;

import co.predia.cierre.negocio.Propietario;
import co.predia.cierre.negocio.PropietarioRepository;
import co.predia.comun.web.RecursoNoEncontradoException;
import co.predia.comun.web.ReglaNegocioException;
import co.predia.inventario.Inmueble;
import co.predia.inventario.InmuebleRepository;
import co.predia.seguimiento.EnlaceWhatsapp;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Dueño y anuncios de cada inmueble. Predia no entra a Marketplace, TikTok ni Instagram: solo lleva la cuenta de dónde
 * está anunciado cada inmueble y avisa ({@link ReglasAnuncios}) cuando hay algo que retirar o corregir.
 */
@Service
public class ServicioPublicaciones {

    private final PublicacionInmuebleRepository publicaciones;
    private final InmuebleRepository inmuebles;
    private final PropietarioRepository propietarios;
    private final Clock reloj;

    public ServicioPublicaciones(PublicacionInmuebleRepository publicaciones, InmuebleRepository inmuebles,
                                 PropietarioRepository propietarios, Clock reloj) {
        this.publicaciones = publicaciones;
        this.inmuebles = inmuebles;
        this.propietarios = propietarios;
        this.reloj = reloj;
    }

    public record PublicacionDto(CanalPublicacion canal, String enlace, BigDecimal precioPublicado,
                                 java.time.Instant publicadoEn, boolean precioDesactualizado) {
    }

    public record DuenoDto(Long id, String nombre, String telefono, String numeroWhatsapp) {
    }

    public record Extra(DuenoDto dueno, List<PublicacionDto> publicaciones, ReglasAnuncios.Alerta alerta) {
    }

    public record Resumen(int paraRetirar, int precioViejo) {
    }

    public record ExtrasInventario(Map<Long, Extra> porInmueble, Resumen resumen) {
    }

    // ---------- Lectura ----------

    @Transactional(readOnly = true)
    public List<PublicacionDto> publicaciones(Long inmobiliariaId, Long inmuebleId) {
        Inmueble inmueble = inmueble(inmobiliariaId, inmuebleId);
        return publicaciones.findByInmobiliariaIdAndInmuebleIdAndRetiradoEnIsNullOrderByCanalAsc(inmobiliariaId, inmuebleId)
                .stream().map(p -> dto(p, inmueble)).toList();
    }

    /** Todo lo que la lista del inventario necesita de una vez: dueño, anuncios y alerta de cada inmueble. */
    @Transactional(readOnly = true)
    public ExtrasInventario extras(Long inmobiliariaId) {
        List<Inmueble> todos = inmuebles.findByInmobiliariaIdOrderByTituloAsc(inmobiliariaId);
        Map<Long, List<PublicacionInmueble>> activas = publicaciones.findByInmobiliariaIdAndRetiradoEnIsNull(inmobiliariaId)
                .stream().collect(Collectors.groupingBy(PublicacionInmueble::getInmuebleId));
        Map<Long, Propietario> duenos = new HashMap<>();
        propietarios.findAllById(todos.stream().map(Inmueble::getPropietarioId).filter(id -> id != null)
                        .collect(Collectors.toSet()))
                .stream().filter(p -> p.getInmobiliariaId().equals(inmobiliariaId)).forEach(p -> duenos.put(p.getId(), p));

        Map<Long, Extra> porInmueble = new LinkedHashMap<>();
        int retirar = 0;
        int viejo = 0;
        for (Inmueble i : todos) {
            List<PublicacionInmueble> pubs = activas.getOrDefault(i.getId(), List.of());
            var alerta = ReglasAnuncios.evaluar(i.getEstado(), i.precioReferencia(),
                    pubs.stream().map(PublicacionInmueble::getPrecioPublicado).toList());
            if (alerta.orElse(null) == ReglasAnuncios.Alerta.RETIRAR) {
                retirar++;
            } else if (alerta.isPresent()) {
                viejo++;
            }
            Propietario p = i.getPropietarioId() == null ? null : duenos.get(i.getPropietarioId());
            porInmueble.put(i.getId(), new Extra(p == null ? null : dueno(p),
                    pubs.stream().sorted(java.util.Comparator.comparing(PublicacionInmueble::getCanal))
                            .map(x -> dto(x, i)).toList(), alerta.orElse(null)));
        }
        return new ExtrasInventario(porInmueble, new Resumen(retirar, viejo));
    }

    // ---------- Escritura ----------

    /** Activa el anuncio de un canal o, si ya está activo, actualiza su enlace y su precio. */
    @Transactional
    public PublicacionDto guardar(Long inmobiliariaId, Long inmuebleId, CanalPublicacion canal, String enlace,
                                  BigDecimal precioPublicado) {
        Inmueble inmueble = inmueble(inmobiliariaId, inmuebleId);
        String limpio = enlaceValido(enlace);
        if (precioPublicado != null && precioPublicado.signum() <= 0) {
            throw new ReglaNegocioException("El precio del anuncio debe ser mayor a cero.");
        }
        PublicacionInmueble p = publicaciones
                .findByInmobiliariaIdAndInmuebleIdAndCanalAndRetiradoEnIsNull(inmobiliariaId, inmuebleId, canal)
                .orElse(null);
        if (p == null) {
            BigDecimal precio = precioPublicado != null ? precioPublicado : inmueble.precioReferencia();
            p = new PublicacionInmueble(inmobiliariaId, inmuebleId, canal, limpio, precio, reloj.instant());
        } else {
            p.actualizar(limpio, precioPublicado != null ? precioPublicado : p.getPrecioPublicado());
        }
        return dto(publicaciones.save(p), inmueble);
    }

    /** «Ya lo corregí»: el anuncio ahora muestra el precio actual del inmueble. */
    @Transactional
    public PublicacionDto ponerPrecioAlDia(Long inmobiliariaId, Long inmuebleId, CanalPublicacion canal) {
        Inmueble inmueble = inmueble(inmobiliariaId, inmuebleId);
        PublicacionInmueble p = activa(inmobiliariaId, inmuebleId, canal);
        p.ponerPrecioAlDia(inmueble.precioReferencia());
        return dto(publicaciones.save(p), inmueble);
    }

    /** «Ya lo retiré»: el anuncio queda en el historial con la fecha de retiro. */
    @Transactional
    public void retirar(Long inmobiliariaId, Long inmuebleId, CanalPublicacion canal) {
        inmueble(inmobiliariaId, inmuebleId);
        PublicacionInmueble p = activa(inmobiliariaId, inmuebleId, canal);
        p.retirar(reloj.instant());
        publicaciones.save(p);
    }

    /** Asigna (o quita, con null) el dueño del inmueble. Solo uno de la misma inmobiliaria. */
    @Transactional
    public DuenoDto asignarDueno(Long inmobiliariaId, Long inmuebleId, Long propietarioId) {
        Inmueble inmueble = inmueble(inmobiliariaId, inmuebleId);
        if (propietarioId == null) {
            inmueble.setPropietarioId(null);
            inmuebles.save(inmueble);
            return null;
        }
        Propietario p = propietarios.findByIdAndInmobiliariaId(propietarioId, inmobiliariaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Propietario", propietarioId));
        inmueble.setPropietarioId(p.getId());
        inmuebles.save(inmueble);
        return dueno(p);
    }

    // ---------- Apoyo ----------

    private PublicacionInmueble activa(Long inmobiliariaId, Long inmuebleId, CanalPublicacion canal) {
        return publicaciones.findByInmobiliariaIdAndInmuebleIdAndCanalAndRetiradoEnIsNull(inmobiliariaId, inmuebleId, canal)
                .orElseThrow(() -> new RecursoNoEncontradoException("Anuncio activo en " + canal, inmuebleId));
    }

    private Inmueble inmueble(Long inmobiliariaId, Long inmuebleId) {
        return inmuebles.findByIdAndInmobiliariaId(inmuebleId, inmobiliariaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Inmueble", inmuebleId));
    }

    private static PublicacionDto dto(PublicacionInmueble p, Inmueble i) {
        return new PublicacionDto(p.getCanal(), p.getEnlace(), p.getPrecioPublicado(), p.getPublicadoEn(),
                ReglasAnuncios.desactualizado(p.getPrecioPublicado(), i.precioReferencia()));
    }

    private static DuenoDto dueno(Propietario p) {
        return new DuenoDto(p.getId(), p.getNombre(), p.getTelefono(), EnlaceWhatsapp.normalizar(p.getTelefono()));
    }

    /** El enlace es opcional. Si viene, debe ser http o https: la interfaz lo muestra como enlace y no puede ser «javascript:». */
    static String enlaceValido(String enlace) {
        if (enlace == null || enlace.isBlank()) {
            return null;
        }
        String limpio = enlace.strip();
        try {
            URI uri = URI.create(limpio);
            boolean web = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
            if (!web || uri.getHost() == null || limpio.length() > 500) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException e) {
            throw new ReglaNegocioException("El enlace del anuncio debe empezar por http:// o https://.");
        }
        return limpio;
    }
}
