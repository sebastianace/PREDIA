package co.predia.marca;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** SQL explícito: el logo vive en otra tabla para que leer la marca nunca cargue bytes. Toda consulta filtra por inmobiliaria. */
@Repository
public class MarcaRepositorio {

    public record Fila(Long inmobiliariaId, String nombreComercial, String subtitulo, String colorPrincipal,
                       TipoLetra tipoLetra, String whatsapp, String instagram, String tiktok, String facebook,
                       String correo, String sitioWeb, String servicios, String dominio) {
    }

    public record LogoFila(byte[] imagen, boolean transparente, int ancho, int alto, String version) {
    }

    private final JdbcTemplate jdbc;

    public MarcaRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String COLUMNAS = "inmobiliaria_id, nombre_comercial, subtitulo, color_principal, tipo_letra, "
            + "whatsapp, instagram, tiktok, facebook, correo, sitio_web, servicios, dominio";

    private static Fila fila(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        return new Fila(rs.getLong("inmobiliaria_id"), rs.getString("nombre_comercial"), rs.getString("subtitulo"),
                rs.getString("color_principal"), TipoLetra.valueOf(rs.getString("tipo_letra")), rs.getString("whatsapp"),
                rs.getString("instagram"), rs.getString("tiktok"), rs.getString("facebook"), rs.getString("correo"),
                rs.getString("sitio_web"), rs.getString("servicios"), rs.getString("dominio"));
    }

    public Optional<Fila> leer(Long inmobiliariaId) {
        return jdbc.query("SELECT " + COLUMNAS + " FROM marca_inmobiliaria WHERE inmobiliaria_id = ?",
                MarcaRepositorio::fila, inmobiliariaId).stream().findFirst();
    }

    public Optional<Fila> porDominio(String dominio) {
        return jdbc.query("SELECT " + COLUMNAS + " FROM marca_inmobiliaria WHERE lower(dominio) = lower(?)",
                MarcaRepositorio::fila, dominio).stream().findFirst();
    }

    public long contarInmobiliarias() {
        Long n = jdbc.queryForObject("SELECT count(*) FROM inmobiliaria", Long.class);
        return n == null ? 0 : n;
    }

    /** La marca de la única inmobiliaria de la instalación (el caso del piloto); vacío si hay varias o ninguna. */
    public Optional<Fila> deLaUnicaInmobiliaria() {
        if (contarInmobiliarias() != 1) {
            return Optional.empty();
        }
        return jdbc.query("SELECT " + COLUMNAS + " FROM marca_inmobiliaria", MarcaRepositorio::fila).stream().findFirst();
    }

    public void guardar(Fila f) {
        jdbc.update("""
                INSERT INTO marca_inmobiliaria (inmobiliaria_id, nombre_comercial, subtitulo, color_principal, tipo_letra,
                    whatsapp, instagram, tiktok, facebook, correo, sitio_web, servicios, dominio)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (inmobiliaria_id) DO UPDATE SET nombre_comercial = EXCLUDED.nombre_comercial,
                    subtitulo = EXCLUDED.subtitulo, color_principal = EXCLUDED.color_principal,
                    tipo_letra = EXCLUDED.tipo_letra, whatsapp = EXCLUDED.whatsapp, instagram = EXCLUDED.instagram,
                    tiktok = EXCLUDED.tiktok, facebook = EXCLUDED.facebook, correo = EXCLUDED.correo,
                    sitio_web = EXCLUDED.sitio_web, servicios = EXCLUDED.servicios, dominio = EXCLUDED.dominio,
                    actualizado_en = now()
                """, f.inmobiliariaId(), f.nombreComercial(), f.subtitulo(), f.colorPrincipal(), f.tipoLetra().name(),
                f.whatsapp(), f.instagram(), f.tiktok(), f.facebook(), f.correo(), f.sitioWeb(), f.servicios(), f.dominio());
    }

    public Optional<LogoFila> leerLogo(Long inmobiliariaId) {
        List<LogoFila> filas = jdbc.query("SELECT imagen, transparente, ancho, alto, version FROM logo_marca "
                        + "WHERE inmobiliaria_id = ?",
                (rs, n) -> new LogoFila(rs.getBytes("imagen"), rs.getBoolean("transparente"), rs.getInt("ancho"),
                        rs.getInt("alto"), rs.getString("version")), inmobiliariaId);
        return filas.stream().findFirst();
    }

    public void guardarLogo(Long inmobiliariaId, ProcesadorLogo.Logo logo) {
        jdbc.update("""
                INSERT INTO logo_marca (inmobiliaria_id, imagen, transparente, ancho, alto, version)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (inmobiliaria_id) DO UPDATE SET imagen = EXCLUDED.imagen, transparente = EXCLUDED.transparente,
                    ancho = EXCLUDED.ancho, alto = EXCLUDED.alto, version = EXCLUDED.version, actualizado_en = now()
                """, inmobiliariaId, logo.png(), logo.transparente(), logo.ancho(), logo.alto(), logo.version());
    }

    public void borrarLogo(Long inmobiliariaId) {
        jdbc.update("DELETE FROM logo_marca WHERE inmobiliaria_id = ?", inmobiliariaId);
    }

    public record IconoFila(byte[] png192, byte[] png512, String version) {
    }

    public Optional<IconoFila> leerIcono(Long inmobiliariaId) {
        return jdbc.query("SELECT png192, png512, version FROM icono_marca WHERE inmobiliaria_id = ?",
                (rs, n) -> new IconoFila(rs.getBytes("png192"), rs.getBytes("png512"), rs.getString("version")),
                inmobiliariaId).stream().findFirst();
    }

    /** Solo la versión: para saber si hay ícono sin cargar sus bytes. */
    public Optional<String> versionIcono(Long inmobiliariaId) {
        return jdbc.queryForList("SELECT version FROM icono_marca WHERE inmobiliaria_id = ?", String.class, inmobiliariaId)
                .stream().findFirst();
    }

    public void guardarIcono(Long inmobiliariaId, ProcesadorIcono.Icono icono) {
        jdbc.update("""
                INSERT INTO icono_marca (inmobiliaria_id, png192, png512, version) VALUES (?, ?, ?, ?)
                ON CONFLICT (inmobiliaria_id) DO UPDATE SET png192 = EXCLUDED.png192, png512 = EXCLUDED.png512,
                    version = EXCLUDED.version, actualizado_en = now()
                """, inmobiliariaId, icono.png192(), icono.png512(), icono.version());
    }

    public void borrarIcono(Long inmobiliariaId) {
        jdbc.update("DELETE FROM icono_marca WHERE inmobiliaria_id = ?", inmobiliariaId);
    }
}
