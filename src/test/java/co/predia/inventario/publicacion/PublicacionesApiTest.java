package co.predia.inventario.publicacion;

import co.predia.cierre.negocio.EstadoCivil;
import co.predia.cierre.negocio.Propietario;
import co.predia.cierre.negocio.TipoPersona;
import co.predia.inmobiliaria.Inmobiliaria;
import co.predia.inmobiliaria.Rol;
import co.predia.inmobiliaria.Usuario;
import co.predia.inventario.EstadoInmueble;
import co.predia.inventario.Inmueble;
import co.predia.soporte.PruebaIntegracion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PublicacionesApiTest extends PruebaIntegracion {

    @Autowired JdbcTemplate jdbc;

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private void publicar(Usuario u, Inmueble i, String canal, String cuerpo) throws Exception {
        mvc.perform(put("/api/inmuebles/" + i.getId() + "/publicaciones/" + canal).header("Authorization", bearer(u))
                .contentType(JSON).content(cuerpo)).andExpect(status().isOk());
    }

    @Test
    void sinSesionOConRolDeCompradorNoHayAcceso() throws Exception {
        mvc.perform(get("/api/inventario/extras")).andExpect(status().isUnauthorized());
    }

    @Test
    void alActivarUnCanalElPrecioDelAnuncioEsElPrecioActualDelInmueble() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Anuncios");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Inmueble inmueble = crearInmueble(inmobiliaria, "ANU-1");

        mvc.perform(put("/api/inmuebles/" + inmueble.getId() + "/publicaciones/MARKETPLACE")
                        .header("Authorization", bearer(asesor)).contentType(JSON)
                        .content("{\"enlace\":\"https://www.facebook.com/marketplace/item/123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canal").value("MARKETPLACE"))
                .andExpect(jsonPath("$.precioPublicado").value(200000000))
                .andExpect(jsonPath("$.precioDesactualizado").value(false));

        mvc.perform(get("/api/inmuebles/" + inmueble.getId() + "/publicaciones").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void elEnlaceDebeSerHttpOHttps() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Enlace");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Inmueble inmueble = crearInmueble(inmobiliaria, "ENL-1");

        mvc.perform(put("/api/inmuebles/" + inmueble.getId() + "/publicaciones/INSTAGRAM")
                        .header("Authorization", bearer(asesor)).contentType(JSON).content("{\"enlace\":\"javascript:alert(1)\"}"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/api/inmuebles/" + inmueble.getId() + "/publicaciones").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void siCambiaElPrecioDelInmuebleElAnuncioQuedaConPrecioViejoHastaCorregirlo() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Precio Viejo");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Inmueble inmueble = crearInmueble(inmobiliaria, "PRE-1");
        publicar(asesor, inmueble, "MARKETPLACE", "{}");

        inmueble.setPrecioVenta(new BigDecimal("190000000"));
        inmuebles.save(inmueble);

        mvc.perform(get("/api/inventario/extras").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.resumen.precioViejo").value(1))
                .andExpect(jsonPath("$.resumen.paraRetirar").value(0))
                .andExpect(jsonPath("$.porInmueble['" + inmueble.getId() + "'].alerta").value("PRECIO_VIEJO"))
                .andExpect(jsonPath("$.porInmueble['" + inmueble.getId() + "'].publicaciones[0].precioPublicado").value(200000000))
                .andExpect(jsonPath("$.porInmueble['" + inmueble.getId() + "'].publicaciones[0].precioDesactualizado").value(true));

        mvc.perform(post("/api/inmuebles/" + inmueble.getId() + "/publicaciones/MARKETPLACE/precio-al-dia")
                        .header("Authorization", bearer(asesor)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.precioPublicado").value(190000000));
        mvc.perform(get("/api/inventario/extras").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.resumen.precioViejo").value(0));
    }

    @Test
    void unInmuebleVendidoQueSigueAnunciadoSeDebeRetirarYDejaDeContarAlRetirarlo() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Retirar");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Inmueble inmueble = crearInmueble(inmobiliaria, "RET-1");
        publicar(asesor, inmueble, "MARKETPLACE", "{}");
        publicar(asesor, inmueble, "INSTAGRAM", "{}");
        inmueble.setEstado(EstadoInmueble.VENDIDO);
        inmuebles.save(inmueble);

        mvc.perform(get("/api/inventario/extras").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.resumen.paraRetirar").value(1))
                .andExpect(jsonPath("$.porInmueble['" + inmueble.getId() + "'].alerta").value("RETIRAR"))
                .andExpect(jsonPath("$.porInmueble['" + inmueble.getId() + "'].publicaciones", hasSize(2)));

        mvc.perform(post("/api/inmuebles/" + inmueble.getId() + "/publicaciones/MARKETPLACE/retirar")
                .header("Authorization", bearer(asesor))).andExpect(status().isNoContent());
        // Con un canal que sigue publicado, todavía hay algo que retirar.
        mvc.perform(get("/api/inventario/extras").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.resumen.paraRetirar").value(1))
                .andExpect(jsonPath("$.porInmueble['" + inmueble.getId() + "'].publicaciones", hasSize(1)));

        mvc.perform(post("/api/inmuebles/" + inmueble.getId() + "/publicaciones/INSTAGRAM/retirar")
                .header("Authorization", bearer(asesor))).andExpect(status().isNoContent());
        mvc.perform(get("/api/inventario/extras").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.resumen.paraRetirar").value(0));

        // El anuncio retirado queda en el historial con su fecha de retiro (no se borra).
        assertThat(jdbc.queryForObject("SELECT count(*) FROM publicacion_inmueble WHERE inmueble_id = ? AND retirado_en IS NOT NULL",
                Integer.class, inmueble.getId())).isEqualTo(2);
        // Retirar algo que ya no está activo no existe.
        mvc.perform(post("/api/inmuebles/" + inmueble.getId() + "/publicaciones/INSTAGRAM/retirar")
                .header("Authorization", bearer(asesor))).andExpect(status().isNotFound());
    }

    @Test
    void sePuedeVolverAPublicarUnCanalYaRetirado() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Republicar");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Inmueble inmueble = crearInmueble(inmobiliaria, "REP-1");
        publicar(asesor, inmueble, "TIKTOK", "{}");
        mvc.perform(post("/api/inmuebles/" + inmueble.getId() + "/publicaciones/TIKTOK/retirar")
                .header("Authorization", bearer(asesor))).andExpect(status().isNoContent());

        publicar(asesor, inmueble, "TIKTOK", "{}");
        mvc.perform(get("/api/inmuebles/" + inmueble.getId() + "/publicaciones").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void elDuenoSeAsignaYSeMuestraConSuCelularYSoloDeLaMismaInmobiliaria() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Dueno");
        Inmobiliaria otra = crearInmobiliaria("Inmobiliaria Otra Dueno");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Usuario ajeno = crearUsuario(otra, Rol.ASESOR);
        Inmueble inmueble = crearInmueble(inmobiliaria, "DUE-1");
        Propietario dueno = crearPropietario(inmobiliaria, asesor, "Ricardo Barrera", "r@ejemplo.test",
                TipoPersona.NATURAL, EstadoCivil.SOLTERO);
        Propietario deOtra = crearPropietario(otra, ajeno, "Dueño Ajeno", "a@ejemplo.test", TipoPersona.NATURAL,
                EstadoCivil.SOLTERO);

        mvc.perform(put("/api/inmuebles/" + inmueble.getId() + "/propietario").header("Authorization", bearer(asesor))
                        .contentType(JSON).content("{\"propietarioId\":" + dueno.getId() + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Ricardo Barrera"));
        mvc.perform(put("/api/inmuebles/" + inmueble.getId() + "/propietario").header("Authorization", bearer(asesor))
                        .contentType(JSON).content("{\"propietarioId\":" + deOtra.getId() + "}"))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/inventario/extras").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.porInmueble['" + inmueble.getId() + "'].dueno.nombre").value("Ricardo Barrera"))
                .andExpect(jsonPath("$.porInmueble['" + inmueble.getId() + "'].dueno.numeroWhatsapp").value("573000000000"));

        // Quitar al dueño no borra el inmueble.
        mvc.perform(put("/api/inmuebles/" + inmueble.getId() + "/propietario").header("Authorization", bearer(asesor))
                .contentType(JSON).content("{\"propietarioId\":null}")).andExpect(status().isOk());
        mvc.perform(get("/api/inventario/extras").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.porInmueble['" + inmueble.getId() + "'].dueno").doesNotExist());
    }

    @Test
    void unAsesorDeOtraInmobiliariaNoVeNiToca() throws Exception {
        Inmobiliaria a = crearInmobiliaria("Inmobiliaria Anuncios A");
        Inmobiliaria b = crearInmobiliaria("Inmobiliaria Anuncios B");
        Usuario asesorA = crearUsuario(a, Rol.ASESOR);
        Usuario asesorB = crearUsuario(b, Rol.ASESOR);
        Inmueble deA = crearInmueble(a, "AISL-1");
        publicar(asesorA, deA, "MARKETPLACE", "{}");

        mvc.perform(get("/api/inmuebles/" + deA.getId() + "/publicaciones").header("Authorization", bearer(asesorB)))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/inmuebles/" + deA.getId() + "/publicaciones/MARKETPLACE").header("Authorization", bearer(asesorB))
                .contentType(JSON).content("{}")).andExpect(status().isNotFound());
        mvc.perform(post("/api/inmuebles/" + deA.getId() + "/publicaciones/MARKETPLACE/retirar")
                .header("Authorization", bearer(asesorB))).andExpect(status().isNotFound());
        mvc.perform(get("/api/inventario/extras").header("Authorization", bearer(asesorB)))
                .andExpect(jsonPath("$.porInmueble").isEmpty()).andExpect(jsonPath("$.resumen.paraRetirar").value(0));
    }
}
