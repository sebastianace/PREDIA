package co.predia.marca;

import co.predia.inmobiliaria.Inmobiliaria;
import co.predia.inmobiliaria.Rol;
import co.predia.inmobiliaria.Usuario;
import co.predia.soporte.PruebaIntegracion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MarcaApiTest extends PruebaIntegracion {

    @Autowired ServicioMarca servicio;

    private static final String HELEN = """
            {"nombreComercial":"Helen Rodríguez","subtitulo":"Asesora Inmobiliaria","colorPrincipal":"#237FC0",
             "tipoLetra":"CLASICA","whatsapp":"311 877 7719","instagram":"@helenjohanna07","tiktok":"helenrodriguez617",
             "facebook":"Asesoria Inmobiliaria Helen Rodriguez","correo":"helenjohanna07@gmail.com",
             "servicios":["Especialista en reducción de crédito hipotecario, Ley 546 de 1999"] %s}""";

    private static byte[] logoPng() throws Exception {
        var img = new BufferedImage(600, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x23, 0x7f, 0xc0));
        g.fillRect(50, 60, 500, 180);
        g.dispose();
        var o = new ByteArrayOutputStream();
        ImageIO.write(img, "png", o);
        return o.toByteArray();
    }

    private void guardarHelen(Usuario admin, String extra) throws Exception {
        mvc.perform(put("/api/marca").header("Authorization", bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                .content(HELEN.formatted(extra))).andExpect(status().isOk());
    }

    @Test
    void sinSesionSoloSeVeLaMarcaPublica() throws Exception {
        mvc.perform(get("/api/marca")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/marca/publica")).andExpect(status().isOk());
        mvc.perform(put("/api/marca").contentType(MediaType.APPLICATION_JSON).content(HELEN.formatted(""))).andExpect(status().isUnauthorized());
    }

    @Test
    void elAdministradorGuardaLaMarcaYElPersonalLaVeConSuPaleta() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Marca Helen");
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        guardarHelen(admin, "");

        mvc.perform(get("/api/marca").header("Authorization", bearer(asesor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configurada").value(true))
                .andExpect(jsonPath("$.nombreComercial").value("Helen Rodríguez"))
                .andExpect(jsonPath("$.colorPrincipal").value("#237fc0"))
                .andExpect(jsonPath("$.tipoLetra").value("CLASICA"))
                .andExpect(jsonPath("$.numeroWhatsapp").value("573118777719"))
                .andExpect(jsonPath("$.sitioWeb").doesNotExist())
                .andExpect(jsonPath("$.paleta.marca").value("#237fc0"))
                .andExpect(jsonPath("$.paleta.oscuro").isNotEmpty())
                .andExpect(jsonPath("$.avisos[0]", containsString("4,3:1")))
                .andExpect(jsonPath("$.servicios", hasSize(1)));
    }

    @Test
    void soloElAdministradorPuedeCambiarLaMarca() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Marca Permisos");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);

        mvc.perform(put("/api/marca").header("Authorization", bearer(asesor)).contentType(MediaType.APPLICATION_JSON)
                .content(HELEN.formatted(""))).andExpect(status().isForbidden());
        mvc.perform(multipart("/api/marca/logo").file(new MockMultipartFile("archivo", "l.png", "image/png", logoPng()))
                .with(r -> { r.setMethod("PUT"); return r; }).header("Authorization", bearer(asesor))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/marca/logo").header("Authorization", bearer(asesor))).andExpect(status().isForbidden());
        mvc.perform(get("/api/marca/paleta").param("color", "#237fc0").header("Authorization", bearer(asesor))).andExpect(status().isForbidden());
    }

    @Test
    void cadaInmobiliariaSoloVeLaSuya() throws Exception {
        Inmobiliaria a = crearInmobiliaria("Inmobiliaria Marca A");
        Inmobiliaria b = crearInmobiliaria("Inmobiliaria Marca B");
        Usuario adminA = crearUsuario(a, Rol.ADMIN);
        Usuario adminB = crearUsuario(b, Rol.ADMIN);
        guardarHelen(adminA, "");

        mvc.perform(get("/api/marca").header("Authorization", bearer(adminB)))
                .andExpect(jsonPath("$.configurada").value(false))
                .andExpect(jsonPath("$.nombreComercial").value("Inmobiliaria Marca B"))
                .andExpect(jsonPath("$.logo").doesNotExist());
    }

    @Test
    void elLogoSeProcesaYSeEntregaEnLaMarcaPeroPrimeroHayQueGuardarLaMarca() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Marca Logo");
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);
        var archivo = new MockMultipartFile("archivo", "logo.png", "image/png", logoPng());

        mvc.perform(multipart("/api/marca/logo").file(archivo).with(r -> { r.setMethod("PUT"); return r; })
                .header("Authorization", bearer(admin))).andExpect(status().isUnprocessableEntity());

        guardarHelen(admin, "");
        mvc.perform(multipart("/api/marca/logo").file(archivo).with(r -> { r.setMethod("PUT"); return r; })
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logo", startsWith("data:image/png;base64,")))
                .andExpect(jsonPath("$.logoTransparente").value(true))
                .andExpect(jsonPath("$.logoVersion").isNotEmpty());

        mvc.perform(delete("/api/marca/logo").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.logo").doesNotExist());
    }

    @Test
    void rechazaUnSvgOUnArchivoQueNoEsImagen() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Marca Svg");
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);
        guardarHelen(admin, "");

        for (var archivo : new MockMultipartFile[]{
                new MockMultipartFile("archivo", "l.svg", "image/svg+xml", "<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>".getBytes()),
                new MockMultipartFile("archivo", "l.png", "image/png", "no soy una imagen".getBytes())}) {
            mvc.perform(multipart("/api/marca/logo").file(archivo).with(r -> { r.setMethod("PUT"); return r; })
                    .header("Authorization", bearer(admin))).andExpect(status().isUnprocessableEntity());
        }
    }

    @Test
    void laMarcaPublicaSeResuelvePorLaDireccionPropia() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Marca Dominio");
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);
        guardarHelen(admin, ",\"dominio\":\"helen.prueba.test\"");

        mvc.perform(get("/api/marca/publica").with(r -> { r.setServerName("helen.prueba.test"); return r; }))
                .andExpect(status().isOk()).andExpect(jsonPath("$.configurada").value(true))
                .andExpect(jsonPath("$.nombreComercial").value("Helen Rodríguez"));
        // Con otro dominio no se filtra la marca de nadie: hay varias inmobiliarias, así que se muestra el diseño de Predia.
        mvc.perform(get("/api/marca/publica").with(r -> { r.setServerName("otro.prueba.test"); return r; }))
                .andExpect(jsonPath("$.configurada").value(false)).andExpect(jsonPath("$.nombreComercial").doesNotExist());
    }

    @Test
    void dosInmobiliariasNoPuedenUsarLaMismaDireccion() throws Exception {
        Usuario adminA = crearUsuario(crearInmobiliaria("Inmobiliaria Marca Dup A"), Rol.ADMIN);
        Usuario adminB = crearUsuario(crearInmobiliaria("Inmobiliaria Marca Dup B"), Rol.ADMIN);
        guardarHelen(adminA, ",\"dominio\":\"repetida.prueba.test\"");

        mvc.perform(put("/api/marca").header("Authorization", bearer(adminB)).contentType(MediaType.APPLICATION_JSON)
                        .content(HELEN.formatted(",\"dominio\":\"REPETIDA.prueba.test\"")))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.detail", containsString("otra inmobiliaria")));
    }

    @Test
    void laVistaPreviaDeLaPaletaNoGuardaNada() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Marca Paleta");
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);

        mvc.perform(get("/api/marca/paleta").param("color", "#237FC0").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.paleta.accion").isNotEmpty());
        mvc.perform(get("/api/marca/paleta").param("color", "azul").header("Authorization", bearer(admin)))
                .andExpect(status().isUnprocessableEntity());
        assertThat(servicio.obtener(inmobiliaria.getId()).configurada()).isFalse();
    }

    @Test
    void laFirmaDeLosCorreosLlevaElNombreYElContactoDeLaInmobiliaria() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Marca Firma");
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);
        assertThat(servicio.firmaCorreo(inmobiliaria.getId())).isEmpty();

        guardarHelen(admin, "");
        assertThat(servicio.firmaCorreo(inmobiliaria.getId())).contains("Helen Rodríguez · Asesora Inmobiliaria")
                .contains("WhatsApp 311 877 7719").contains("helenjohanna07@gmail.com");
    }

    @Test
    void elIconoYElManifiestoSonDeLaInmobiliariaDelDominio() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Marca Icono");
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        String host = "icono-" + inmobiliaria.getId() + ".predia.test";
        guardarHelen(admin, ",\"dominio\":\"" + host + "\"");
        var archivo = new MockMultipartFile("archivo", "icono.png", "image/png", logoPng());

        // Solo el administrador cambia el ícono.
        mvc.perform(multipart("/api/marca/icono").file(archivo).with(r -> { r.setMethod("PUT"); return r; })
                .header("Authorization", bearer(asesor))).andExpect(status().isForbidden());
        // Sin ícono, el manifiesto sale con el nombre y los colores pero sin íconos, y la imagen no existe.
        mvc.perform(get("/api/marca/manifest.webmanifest").with(r -> { r.setServerName(host); return r; }))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Helen Rodríguez"))
                .andExpect(jsonPath("$.icons").doesNotExist());
        mvc.perform(get("/api/marca/icono/192").with(r -> { r.setServerName(host); return r; }))
                .andExpect(status().isNotFound());

        mvc.perform(multipart("/api/marca/icono").file(archivo).with(r -> { r.setMethod("PUT"); return r; })
                .header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.iconoVersion").isNotEmpty());

        // Público (sin sesión) y resuelto por el dominio.
        mvc.perform(get("/api/marca/icono/192").with(r -> { r.setServerName(host); return r; }))
                .andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .content().contentType(MediaType.IMAGE_PNG));
        mvc.perform(get("/api/marca/icono/512").with(r -> { r.setServerName(host); return r; })).andExpect(status().isOk());
        mvc.perform(get("/api/marca/icono/300").with(r -> { r.setServerName(host); return r; })).andExpect(status().isNotFound());
        mvc.perform(get("/api/marca/manifest.webmanifest").with(r -> { r.setServerName(host); return r; }))
                .andExpect(status().isOk()).andExpect(jsonPath("$.icons", hasSize(2)))
                .andExpect(jsonPath("$.display").value("standalone")).andExpect(jsonPath("$.theme_color").isNotEmpty());

        mvc.perform(delete("/api/marca/icono").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.iconoVersion").doesNotExist());
        mvc.perform(get("/api/marca/icono/192").with(r -> { r.setServerName(host); return r; }))
                .andExpect(status().isNotFound());
    }
}
