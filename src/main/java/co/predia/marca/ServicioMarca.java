package co.predia.marca;

import co.predia.comun.web.ReglaNegocioException;
import co.predia.inmobiliaria.InmobiliariaRepository;
import co.predia.seguimiento.EnlaceWhatsapp;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * La marca de cada inmobiliaria (nombre, colores, letra, contacto y logo). Es una configuración sobre la misma aplicación:
 * cada inmobiliaria solo lee y cambia la suya. Lo que se guarda se muestra en pantallas, hoja impresa, portales y correos.
 */
@Service
public class ServicioMarca {

    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern DOMINIO = Pattern.compile("^[a-z0-9]([a-z0-9.-]{0,98}[a-z0-9])?$");

    private final MarcaRepositorio repositorio;
    private final InmobiliariaRepository inmobiliarias;

    public ServicioMarca(MarcaRepositorio repositorio, InmobiliariaRepository inmobiliarias) {
        this.repositorio = repositorio;
        this.inmobiliarias = inmobiliarias;
    }

    public record SolicitudMarca(String nombreComercial, String subtitulo, String colorPrincipal, TipoLetra tipoLetra,
                                 String whatsapp, String instagram, String tiktok, String facebook, String correo,
                                 String sitioWeb, List<String> servicios, String dominio) {
    }

    /** Sin marca configurada, {@code configurada} es false y la interfaz conserva el diseño de Predia. */
    public record Marca(boolean configurada, String nombreComercial, String subtitulo, String colorPrincipal,
                        TipoLetra tipoLetra, String whatsapp, String numeroWhatsapp, String instagram, String tiktok,
                        String facebook, String correo, String sitioWeb, List<String> servicios, String dominio,
                        PaletaMarca.Paleta paleta, List<String> avisos, String logo, boolean logoTransparente,
                        String logoVersion, String iconoVersion) {
    }

    public Marca obtener(Long inmobiliariaId) {
        Optional<MarcaRepositorio.Fila> fila = repositorio.leer(inmobiliariaId);
        if (fila.isEmpty()) {
            String nombre = inmobiliarias.findById(inmobiliariaId).map(i -> i.getNombre()).orElse(null);
            return new Marca(false, nombre, null, null, TipoLetra.MODERNA, null, null, null, null, null, null, null,
                    List.of(), null, null, List.of(), null, false, null, null);
        }
        return aMarca(fila.get());
    }

    /** La marca que se muestra antes de iniciar sesión: la del dominio con que se entró o, si la instalación tiene una sola inmobiliaria, la suya. */
    public Marca publica(String host) {
        return filaPublica(host).map(this::aMarca).orElseGet(() -> new Marca(false, null, null, null, TipoLetra.MODERNA, null, null,
                null, null, null, null, null, List.of(), null, null, List.of(), null, false, null, null));
    }

    private Optional<MarcaRepositorio.Fila> filaPublica(String host) {
        Optional<MarcaRepositorio.Fila> fila = host == null || host.isBlank() ? Optional.empty()
                : repositorio.porDominio(host.toLowerCase(Locale.ROOT));
        return fila.isPresent() ? fila : repositorio.deLaUnicaInmobiliaria();
    }

    public Marca guardar(Long inmobiliariaId, SolicitudMarca solicitud) {
        SolicitudMarca s = normalizar(solicitud);
        try {
            repositorio.guardar(new MarcaRepositorio.Fila(inmobiliariaId, s.nombreComercial(), s.subtitulo(),
                    s.colorPrincipal(), s.tipoLetra(), s.whatsapp(), s.instagram(), s.tiktok(), s.facebook(), s.correo(),
                    s.sitioWeb(), String.join("\n", s.servicios()), s.dominio()));
        } catch (DuplicateKeyException e) {
            throw new ReglaNegocioException("Esa dirección ya la usa otra inmobiliaria.");
        }
        return obtener(inmobiliariaId);
    }

    public Marca guardarLogo(Long inmobiliariaId, byte[] archivo) {
        if (repositorio.leer(inmobiliariaId).isEmpty()) {
            throw new ReglaNegocioException("Primero guarda el nombre y el color de la marca; después sube el logo.");
        }
        repositorio.guardarLogo(inmobiliariaId, ProcesadorLogo.procesar(archivo));
        return obtener(inmobiliariaId);
    }

    public Marca quitarLogo(Long inmobiliariaId) {
        repositorio.borrarLogo(inmobiliariaId);
        return obtener(inmobiliariaId);
    }

    public Marca guardarIcono(Long inmobiliariaId, byte[] archivo) {
        if (repositorio.leer(inmobiliariaId).isEmpty()) {
            throw new ReglaNegocioException("Primero guarda el nombre y el color de la marca; después sube el ícono.");
        }
        repositorio.guardarIcono(inmobiliariaId, ProcesadorIcono.procesar(archivo));
        return obtener(inmobiliariaId);
    }

    public Marca quitarIcono(Long inmobiliariaId) {
        repositorio.borrarIcono(inmobiliariaId);
        return obtener(inmobiliariaId);
    }

    /** El ícono (192 o 512 píxeles) de la inmobiliaria que corresponde al dominio con que se entró; vacío si no tiene. */
    public Optional<byte[]> iconoPublico(String host, int lado) {
        return filaPublica(host).flatMap(f -> repositorio.leerIcono(f.inmobiliariaId()))
                .map(i -> lado == ProcesadorIcono.LADOS[0] ? i.png192() : i.png512());
    }

    /**
     * El manifiesto que permite «Agregar a la pantalla de inicio» con el nombre, los colores y el ícono de la inmobiliaria.
     * Sin marca devuelve el de Predia. No instala una app aparte: solo le da identidad al acceso directo.
     */
    public Map<String, Object> manifiesto(String host) {
        Optional<MarcaRepositorio.Fila> fila = filaPublica(host);
        Map<String, Object> m = new LinkedHashMap<>();
        if (fila.isEmpty()) {
            m.put("name", co.predia.comun.Producto.NOMBRE);
            m.put("short_name", co.predia.comun.Producto.NOMBRE_CORTO);
            m.put("theme_color", "#0b2545");
            m.put("background_color", "#ffffff");
        } else {
            MarcaRepositorio.Fila f = fila.get();
            var paleta = PaletaMarca.derivar(f.colorPrincipal()).paleta();
            m.put("name", f.nombreComercial());
            m.put("short_name", f.nombreComercial().length() <= 12 ? f.nombreComercial()
                    : f.nombreComercial().substring(0, 12).strip());
            m.put("theme_color", paleta.oscuro());
            m.put("background_color", paleta.papel());
            repositorio.versionIcono(f.inmobiliariaId()).ifPresent(v -> m.put("icons", List.of(
                    Map.of("src", "/api/marca/icono/192?v=" + v, "sizes", "192x192", "type", "image/png", "purpose", "any"),
                    Map.of("src", "/api/marca/icono/512?v=" + v, "sizes", "512x512", "type", "image/png", "purpose", "any"))));
        }
        m.put("start_url", "/");
        m.put("scope", "/");
        m.put("display", "standalone");
        m.put("lang", "es-CO");
        return m;
    }

    /** Lo necesario para armar un correo con la identidad de la inmobiliaria; vacío si no tiene marca. */
    public Optional<IdentidadCorreo> identidadCorreo(Long inmobiliariaId) {
        return repositorio.leer(inmobiliariaId).map(f -> {
            var paleta = PaletaMarca.derivar(f.colorPrincipal()).paleta();
            var logo = repositorio.leerLogo(inmobiliariaId);
            byte[] imagen = logo.map(l -> l.transparente() ? ProcesadorLogo.enBlanco(l.imagen()) : l.imagen()).orElse(null);
            return new IdentidadCorreo(f.nombreComercial(), f.subtitulo(), paleta.oscuro(), paleta.accion(), f.whatsapp(),
                    f.correo(), f.sitioWeb(), f.instagram(), imagen, logo.map(MarcaRepositorio.LogoFila::transparente).orElse(false),
                    firma(f));
        });
    }

    public record IdentidadCorreo(String nombre, String subtitulo, String colorOscuro, String colorAccion, String whatsapp,
                                  String correo, String sitioWeb, String instagram, byte[] logoPng, boolean logoEnBlanco,
                                  String firmaTexto) {
    }

    /** La firma de texto de los correos que salen en nombre de la inmobiliaria; vacía si no tiene marca. */
    public String firmaCorreo(Long inmobiliariaId) {
        return repositorio.leer(inmobiliariaId).map(ServicioMarca::firma).orElse("");
    }

    static String firma(MarcaRepositorio.Fila f) {
        List<String> lineas = new ArrayList<>();
        lineas.add(f.nombreComercial() + (vacio(f.subtitulo()) ? "" : " · " + f.subtitulo()));
        if (!vacio(f.whatsapp())) lineas.add("WhatsApp " + f.whatsapp());
        if (!vacio(f.correo())) lineas.add(f.correo());
        if (!vacio(f.sitioWeb())) lineas.add(f.sitioWeb());
        return "\n\n--\n" + String.join("\n", lineas);
    }

    // ---------- Validación (lógica pura) ----------

    static SolicitudMarca normalizar(SolicitudMarca s) {
        String nombre = recortar(s.nombreComercial());
        if (nombre == null) {
            throw new ReglaNegocioException("Falta el nombre comercial.");
        }
        largo(nombre, 100, "El nombre comercial");
        if (!PaletaMarca.esHexValido(s.colorPrincipal())) {
            throw new ReglaNegocioException("El color debe escribirse como #RRGGBB, por ejemplo #237FC0.");
        }
        String correo = recortar(s.correo());
        if (correo != null && (!CORREO.matcher(correo).matches() || correo.length() > 150)) {
            throw new ReglaNegocioException("El correo de la marca no es válido.");
        }
        String web = recortar(s.sitioWeb());
        if (web != null) {
            if (!web.toLowerCase(Locale.ROOT).startsWith("http://") && !web.toLowerCase(Locale.ROOT).startsWith("https://")) {
                web = "https://" + web;
            }
            try {
                java.net.URI uri = java.net.URI.create(web);
                if (uri.getHost() == null || web.length() > 200) throw new IllegalArgumentException();
            } catch (IllegalArgumentException e) {
                throw new ReglaNegocioException("El sitio web no es una dirección válida.");
            }
        }
        List<String> servicios = new ArrayList<>();
        if (s.servicios() != null) {
            for (String linea : s.servicios()) {
                String l = recortar(linea);
                if (l != null) servicios.add(l);
            }
        }
        if (servicios.size() > 4) {
            throw new ReglaNegocioException("Puedes escribir hasta 4 líneas de lo que ofreces.");
        }
        servicios.forEach(l -> largo(l, 150, "Cada línea de lo que ofreces"));
        String dominio = recortar(s.dominio());
        if (dominio != null) {
            dominio = dominio.toLowerCase(Locale.ROOT);
            if (!DOMINIO.matcher(dominio).matches()) {
                throw new ReglaNegocioException("La dirección propia solo puede tener letras, números, puntos y guiones (por ejemplo helen.predia.co).");
            }
        }
        return new SolicitudMarca(nombre, opcional(s.subtitulo(), 100, "El subtítulo"), s.colorPrincipal().toLowerCase(Locale.ROOT),
                s.tipoLetra() == null ? TipoLetra.MODERNA : s.tipoLetra(), opcional(s.whatsapp(), 30, "El WhatsApp"),
                opcional(s.instagram(), 100, "El Instagram"), opcional(s.tiktok(), 100, "El TikTok"),
                opcional(s.facebook(), 150, "El Facebook"), correo, web, List.copyOf(servicios), dominio);
    }

    private static String opcional(String valor, int max, String campo) {
        String v = recortar(valor);
        if (v != null) largo(v, max, campo);
        return v;
    }

    private static void largo(String v, int max, String campo) {
        if (v.length() > max) {
            throw new ReglaNegocioException(campo + " es demasiado largo (máximo " + max + " caracteres).");
        }
    }

    private static String recortar(String v) {
        return v == null || v.isBlank() ? null : v.strip();
    }

    private static boolean vacio(String v) {
        return v == null || v.isBlank();
    }

    // ---------- Armado de la respuesta ----------

    private Marca aMarca(MarcaRepositorio.Fila f) {
        var paleta = PaletaMarca.derivar(f.colorPrincipal());
        var logo = repositorio.leerLogo(f.inmobiliariaId());
        List<String> servicios = vacio(f.servicios()) ? List.of()
                : Arrays.stream(f.servicios().split("\n")).filter(l -> !l.isBlank()).toList();
        return new Marca(true, f.nombreComercial(), f.subtitulo(), f.colorPrincipal(), f.tipoLetra(), f.whatsapp(),
                EnlaceWhatsapp.normalizar(f.whatsapp()), f.instagram(), f.tiktok(), f.facebook(), f.correo(),
                f.sitioWeb(), servicios, f.dominio(), paleta.paleta(), paleta.avisos(),
                logo.map(l -> "data:image/png;base64," + Base64.getEncoder().encodeToString(l.imagen())).orElse(null),
                logo.map(MarcaRepositorio.LogoFila::transparente).orElse(false), logo.map(MarcaRepositorio.LogoFila::version).orElse(null),
                repositorio.versionIcono(f.inmobiliariaId()).orElse(null));
    }
}
