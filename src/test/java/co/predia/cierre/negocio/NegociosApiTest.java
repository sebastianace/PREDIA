package co.predia.cierre.negocio;

import co.predia.comun.seguridad.UsuarioActual;
import co.predia.inmobiliaria.Inmobiliaria;
import co.predia.inmobiliaria.Rol;
import co.predia.inmobiliaria.Usuario;
import co.predia.inventario.Inmueble;
import co.predia.soporte.PruebaIntegracion;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Lo que pidió Helen: cada asesor ve solo sus negocios, un negocio cerrado o cancelado se puede «eliminar» (ocultar) y cada
 * negocio decide qué documentos se piden.
 */
class NegociosApiTest extends PruebaIntegracion {

    @Autowired NegocioService servicio;
    private final ObjectMapper json = new ObjectMapper();

    private record Escenario(Inmobiliaria inmobiliaria, Usuario admin, Usuario ana, Usuario beto, Negocio deAna,
                             Negocio deBeto) {
    }

    private static UsuarioActual actual(Usuario u) {
        return new UsuarioActual(u.getId(), u.getInmobiliariaId(), u.getNombre(), u.getEmail(), u.getRol());
    }

    private Escenario escenario(String nombre) {
        Inmobiliaria inmobiliaria = crearInmobiliaria(nombre);
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);
        Usuario ana = crearUsuario(inmobiliaria, Rol.ASESOR);
        Usuario beto = crearUsuario(inmobiliaria, Rol.ASESOR);
        Inmueble casaAna = crearInmueble(inmobiliaria, nombre.substring(0, 3) + "-A1");
        Inmueble casaBeto = crearInmueble(inmobiliaria, nombre.substring(0, 3) + "-B1");
        Propietario dueno = crearPropietario(inmobiliaria, admin, "Marta Ruiz", "marta@prueba.test", TipoPersona.NATURAL,
                EstadoCivil.SOLTERO);
        Negocio deAna = crearNegocio(inmobiliaria, ana, casaAna, dueno, null);
        Negocio deBeto = crearNegocio(inmobiliaria, beto, casaBeto, dueno, null);
        return new Escenario(inmobiliaria, admin, ana, beto, deAna, deBeto);
    }

    private void cancelar(Escenario e, Usuario quien, Negocio n) {
        servicio.actualizar(actual(quien), n.getId(), new NegocioService.Datos(n.getInmuebleId(), n.getPropietarioId(),
                null, null, false, HipotecaVigente.NO, EstadoNegocio.CANCELADO));
    }

    private JsonNode estado(Usuario quien, Long negocioId) throws Exception {
        String cuerpo = mvc.perform(get("/api/negocios/" + negocioId + "/estado-documental")
                        .header("Authorization", bearer(quien))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo);
    }

    private static JsonNode item(JsonNode estado, String nombre) {
        for (JsonNode i : estado.get("items")) {
            if (nombre.equals(i.get("nombre").asText())) {
                return i;
            }
        }
        return null;
    }

    // ---------- Cada asesor ve solo sus negocios ----------

    @Test
    void unAsesorVeSoloSusNegociosYElAdministradorVeTodos() throws Exception {
        Escenario e = escenario("Visibilidad Negocios");

        mvc.perform(get("/api/negocios").header("Authorization", bearer(e.ana())))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(e.deAna().getId()));
        mvc.perform(get("/api/negocios").header("Authorization", bearer(e.admin())))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void elNegocioDeOtroAsesorResponde404PorTodosLosCaminos() throws Exception {
        Escenario e = escenario("Caminos Negocios");
        String ajeno = "/api/negocios/" + e.deBeto().getId();

        mvc.perform(get(ajeno).header("Authorization", bearer(e.ana()))).andExpect(status().isNotFound());
        mvc.perform(get(ajeno + "/estado-documental").header("Authorization", bearer(e.ana())))
                .andExpect(status().isNotFound());
        mvc.perform(get(ajeno + "/recordatorios").header("Authorization", bearer(e.ana())))
                .andExpect(status().isNotFound());
        mvc.perform(post(ajeno + "/recordatorios").header("Authorization", bearer(e.ana())))
                .andExpect(status().isNotFound());
        mvc.perform(delete(ajeno).header("Authorization", bearer(e.ana()))).andExpect(status().isNotFound());
        mvc.perform(post(ajeno + "/requisitos").header("Authorization", bearer(e.ana()))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Algo\"}")).andExpect(status().isNotFound());
        // El administrador sí.
        mvc.perform(get(ajeno).header("Authorization", bearer(e.admin()))).andExpect(status().isOk());
    }

    // ---------- Eliminar un negocio cerrado o cancelado ----------

    @Test
    void soloSeEliminaUnNegocioCerradoOCanceladoYQuedaOcultoPeroConservado() throws Exception {
        Escenario e = escenario("Eliminar Negocios");
        String ruta = "/api/negocios/" + e.deAna().getId();

        // Abierto: no se puede.
        mvc.perform(delete(ruta).header("Authorization", bearer(e.ana()))).andExpect(status().isUnprocessableEntity());

        cancelar(e, e.ana(), e.deAna());
        mvc.perform(get("/api/negocios").header("Authorization", bearer(e.ana())))
                .andExpect(jsonPath("$[0].puedeEliminar").value(true));
        mvc.perform(delete(ruta).header("Authorization", bearer(e.ana()))).andExpect(status().isOk())
                .andExpect(jsonPath("$.eliminado").value(true));

        // Ya no se ve en la lista del asesor ni en la del administrador, y el asesor no lo alcanza por su id.
        mvc.perform(get("/api/negocios").header("Authorization", bearer(e.ana()))).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/negocios").header("Authorization", bearer(e.admin()))).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get(ruta).header("Authorization", bearer(e.ana()))).andExpect(status().isNotFound());
        // Se conserva: el administrador lo ve entre los eliminados.
        mvc.perform(get("/api/negocios?eliminados=true").header("Authorization", bearer(e.admin())))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].id").value(e.deAna().getId()));
        assertThat(negocios.findById(e.deAna().getId())).isPresent();
    }

    @Test
    void soloElAdministradorRecuperaUnNegocioEliminado() throws Exception {
        Escenario e = escenario("Restaurar Negocios");
        cancelar(e, e.ana(), e.deAna());
        String ruta = "/api/negocios/" + e.deAna().getId();
        mvc.perform(delete(ruta).header("Authorization", bearer(e.ana()))).andExpect(status().isOk());

        mvc.perform(post(ruta + "/restaurar").header("Authorization", bearer(e.ana()))).andExpect(status().isForbidden());
        mvc.perform(post(ruta + "/restaurar").header("Authorization", bearer(e.admin()))).andExpect(status().isOk())
                .andExpect(jsonPath("$.eliminado").value(false));
        mvc.perform(get("/api/negocios").header("Authorization", bearer(e.ana()))).andExpect(jsonPath("$", hasSize(1)));
    }

    // ---------- Qué documentos se piden en cada negocio ----------

    @Test
    void unDocumentoQuitadoDejaDePedirseYSeVuelveAAgregar() throws Exception {
        Escenario e = escenario("Quitar Documentos");
        Long negocio = e.deAna().getId();
        JsonNode antes = estado(e.ana(), negocio);
        JsonNode cedula = item(antes, "Cédula del vendedor");
        assertThat(cedula).isNotNull();

        mvc.perform(delete("/api/negocios/" + negocio + "/requisitos/" + cedula.get("id").asLong())
                        .header("Authorization", bearer(e.ana())))
                .andExpect(status().isOk());
        JsonNode sin = estado(e.ana(), negocio);
        assertThat(item(sin, "Cédula del vendedor")).as("ya no se pide").isNull();
        assertThat(sin.get("obligatoriosQueAplican").asInt()).isEqualTo(antes.get("obligatoriosQueAplican").asInt() - 1);

        // Aparece entre los que se pueden volver a agregar, y no en el otro negocio (que sigue igual).
        mvc.perform(get("/api/negocios/" + negocio + "/requisitos/quitados").header("Authorization", bearer(e.ana())))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].nombre").value("Cédula del vendedor"));
        assertThat(item(estado(e.beto(), e.deBeto().getId()), "Cédula del vendedor")).isNotNull();

        mvc.perform(post("/api/negocios/" + negocio + "/requisitos").header("Authorization", bearer(e.ana()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requisitoId\":" + cedula.get("requisitoId").asLong() + "}"))
                .andExpect(status().isCreated());
        assertThat(item(estado(e.ana(), negocio), "Cédula del vendedor")).as("vuelve a pedirse").isNotNull();
    }

    @Test
    void unDocumentoEscritoAManoValeSoloParaEseNegocioYSeBorraAlQuitarlo() throws Exception {
        Escenario e = escenario("Escribir Documentos");
        Long negocio = e.deAna().getId();
        int antes = estado(e.ana(), negocio).get("obligatoriosQueAplican").asInt();

        mvc.perform(post("/api/negocios/" + negocio + "/requisitos").header("Authorization", bearer(e.ana()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"  Reglamento de propiedad horizontal \",\"vigenciaDias\":90}"))
                .andExpect(status().isCreated());

        JsonNode con = estado(e.ana(), negocio);
        JsonNode nuevo = item(con, "Reglamento de propiedad horizontal");
        assertThat(nuevo).isNotNull();
        assertThat(nuevo.get("requiereFecha").asBoolean()).as("vence a los 90 días").isTrue();
        assertThat(con.get("obligatoriosQueAplican").asInt()).isEqualTo(antes + 1);
        // No aparece en el otro negocio ni en el catálogo general.
        assertThat(item(estado(e.beto(), e.deBeto().getId()), "Reglamento de propiedad horizontal")).isNull();
        mvc.perform(get("/api/requisitos").header("Authorization", bearer(e.admin())))
                .andExpect(jsonPath("$[?(@.nombre=='Reglamento de propiedad horizontal')]", hasSize(0)));

        mvc.perform(delete("/api/negocios/" + negocio + "/requisitos/" + nuevo.get("id").asLong())
                .header("Authorization", bearer(e.ana()))).andExpect(status().isOk());
        assertThat(item(estado(e.ana(), negocio), "Reglamento de propiedad horizontal")).isNull();
        mvc.perform(get("/api/negocios/" + negocio + "/requisitos/quitados").header("Authorization", bearer(e.ana())))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void agregarUnDocumentoValidaElNombreLaVigenciaYQueElNegocioEsteAbierto() throws Exception {
        Escenario e = escenario("Validar Documentos");
        String ruta = "/api/negocios/" + e.deAna().getId() + "/requisitos";

        mvc.perform(post(ruta).header("Authorization", bearer(e.ana())).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"   \"}")).andExpect(status().isUnprocessableEntity());
        mvc.perform(post(ruta).header("Authorization", bearer(e.ana())).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Algo\",\"vigenciaDias\":0}")).andExpect(status().isUnprocessableEntity());

        cancelar(e, e.ana(), e.deAna());
        mvc.perform(post(ruta).header("Authorization", bearer(e.ana())).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Otro\"}")).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void elCatalogoGeneralSigueSiendoSoloDelAdministrador() throws Exception {
        Escenario e = escenario("Catalogo General");
        mvc.perform(get("/api/requisitos").header("Authorization", bearer(e.ana()))).andExpect(status().isOk());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/requisitos/1")
                .header("Authorization", bearer(e.ana())).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }
}
