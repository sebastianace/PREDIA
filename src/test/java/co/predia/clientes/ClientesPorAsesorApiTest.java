package co.predia.clientes;

import co.predia.asistente.ReferenciaException;
import co.predia.asistente.ResolvedorEntidades;
import co.predia.cierre.negocio.EstadoCivil;
import co.predia.cierre.negocio.HipotecaVigente;
import co.predia.cierre.negocio.NegocioService;
import co.predia.cierre.negocio.TipoPersona;
import co.predia.comun.seguridad.UsuarioActual;
import co.predia.comun.web.RecursoNoEncontradoException;
import co.predia.credito.TipoTasa;
import co.predia.inmobiliaria.Inmobiliaria;
import co.predia.inmobiliaria.Rol;
import co.predia.inmobiliaria.Usuario;
import co.predia.inventario.Inmueble;
import co.predia.soporte.PruebaIntegracion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Con «cada asesor ve sus clientes» encendido, ningún camino debe dejar a un asesor tocar al cliente de otro. */
class ClientesPorAsesorApiTest extends PruebaIntegracion {

    @Autowired ResolvedorEntidades resolvedor;
    @Autowired NegocioService negocios;

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private record Escenario(Inmobiliaria inmobiliaria, Usuario admin, Usuario laura, Usuario carlos, Cliente deLaura,
                             Cliente deCarlos, Cliente sinAsesor) {
    }

    private void encender(Usuario admin) throws Exception {
        String actuales = mvc.perform(get("/api/parametros").header("Authorization", bearer(admin)))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(put("/api/parametros").header("Authorization", bearer(admin)).contentType(JSON)
                        .content(actuales.replaceAll("\"clientesPorAsesor\":(true|false|null)", "\"clientesPorAsesor\":true")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.clientesPorAsesor").value(true));
    }

    private Escenario escenario(String nombre, boolean encendido) throws Exception {
        Inmobiliaria i = crearInmobiliaria(nombre);
        crearTasa(i, "Banco " + nombre, TipoTasa.NO_VIS, "0.12");
        Usuario admin = crearUsuario(i, Rol.ADMIN);
        Usuario laura = crearUsuario(i, Rol.ASESOR);
        Usuario carlos = crearUsuario(i, Rol.ASESOR);
        Cliente deLaura = crearCliente(i, laura, "Cliente de Laura", "7500000", "90000000");
        Cliente deCarlos = crearCliente(i, carlos, "Cliente de Carlos", "7500000", "90000000");
        Cliente sin = crearCliente(i, carlos, "Cliente sin asesor", "7500000", "90000000");
        sin.asignarAsesor(null);
        clientes.save(sin);
        if (encendido) encender(admin);
        return new Escenario(i, admin, laura, carlos, deLaura, deCarlos, sin);
    }

    private static UsuarioActual actual(Usuario u) {
        return new UsuarioActual(u.getId(), u.getInmobiliariaId(), u.getNombre(), u.getEmail(), u.getRol());
    }

    @Test
    void porDefectoTodosVenTodosLosClientes() throws Exception {
        Escenario e = escenario("Asesor Compartido", false);
        mvc.perform(get("/api/clientes").header("Authorization", bearer(e.laura())))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/clientes/" + e.deCarlos().getId()).header("Authorization", bearer(e.laura())))
                .andExpect(status().isOk());
    }

    @Test
    void laListaYElSeguimientoSoloTraenLosClientesDelAsesor() throws Exception {
        Escenario e = escenario("Asesor Lista", true);
        mvc.perform(get("/api/clientes").header("Authorization", bearer(e.laura())))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].nombre").value("Cliente de Laura"))
                .andExpect(jsonPath("$[0].asesorNombre").value(e.laura().getNombre()));
        for (Cliente c : new Cliente[]{e.deLaura(), e.deCarlos(), e.sinAsesor()}) {
            jdbcEnvejecer(c);
        }
        mvc.perform(get("/api/seguimiento/hoy").header("Authorization", bearer(e.laura())))
                .andExpect(jsonPath("$.pendientes", hasSize(1)))
                .andExpect(jsonPath("$.pendientes[0].nombre").value("Cliente de Laura"));
        // El administrador ve los de todos, también el que quedó sin asesor.
        mvc.perform(get("/api/clientes").header("Authorization", bearer(e.admin()))).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/seguimiento/hoy").header("Authorization", bearer(e.admin())))
                .andExpect(jsonPath("$.pendientes", hasSize(3)));
    }

    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    private void jdbcEnvejecer(Cliente c) {
        jdbc.update("UPDATE cliente SET creado_en = now() - interval '10 days' WHERE id = ?", c.getId());
    }

    @Test
    void ningunCaminoPorIdDejaTocarAlClienteDeOtroAsesor() throws Exception {
        Escenario e = escenario("Asesor Caminos", true);
        String id = String.valueOf(e.deCarlos().getId());
        String laura = bearer(e.laura());
        Inmueble inmueble = crearInmueble(e.inmobiliaria(), "ASE-1");

        // Ficha, edición, supresión y presupuesto
        mvc.perform(get("/api/clientes/" + id).header("Authorization", laura)).andExpect(status().isNotFound());
        mvc.perform(put("/api/clientes/" + id).header("Authorization", laura).contentType(JSON)
                .content("{\"nombre\":\"X\",\"ingresoFamiliar\":1,\"intencion\":\"COMPRAR\"}")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/clientes/" + id).header("Authorization", laura)).andExpect(status().isNotFound());
        mvc.perform(get("/api/clientes/" + id + "/presupuesto").header("Authorization", laura)).andExpect(status().isNotFound());
        // Foto de perfil
        mvc.perform(get("/api/clientes/" + id + "/foto").header("Authorization", laura)).andExpect(status().isNotFound());
        // Seguimiento
        mvc.perform(get("/api/clientes/" + id + "/seguimiento").header("Authorization", laura)).andExpect(status().isNotFound());
        mvc.perform(put("/api/clientes/" + id + "/seguimiento").header("Authorization", laura).contentType(JSON)
                .content("{\"estado\":\"CONVERSANDO\"}")).andExpect(status().isNotFound());
        mvc.perform(post("/api/seguimiento/clientes/" + id + "/borrador").header("Authorization", laura)).andExpect(status().isNotFound());
        mvc.perform(post("/api/seguimiento/clientes/" + id + "/posponer").header("Authorization", laura).contentType(JSON)
                .content("{\"dias\":3}")).andExpect(status().isNotFound());
        mvc.perform(post("/api/clientes/" + id + "/contactos").header("Authorization", laura).contentType(JSON)
                .content("{\"canal\":\"WHATSAPP\"}")).andExpect(status().isNotFound());
        // Inmuebles compartidos con el cliente
        mvc.perform(get("/api/clientes/" + id + "/inmuebles-compartidos").header("Authorization", laura)).andExpect(status().isNotFound());
        mvc.perform(post("/api/clientes/" + id + "/inmuebles-compartidos").header("Authorization", laura).contentType(JSON)
                .content("{\"inmuebleId\":" + inmueble.getId() + "}")).andExpect(status().isNotFound());
        // Simuladores con ese cliente
        mvc.perform(post("/api/creditos/simular").header("Authorization", laura).contentType(JSON)
                .content("{\"inmuebleId\":" + inmueble.getId() + ",\"clienteId\":" + id + "}")).andExpect(status().isNotFound());
        mvc.perform(post("/api/reducciones/simular").header("Authorization", laura).contentType(JSON)
                .content("{\"clienteId\":" + id + ",\"saldo\":100000000,\"tasaEa\":0.11,\"cuotasPendientes\":120,\"abonos\":[]}"))
                .andExpect(status().isNotFound());
        // El cliente sin asesor tampoco es de ningún asesor
        mvc.perform(get("/api/clientes/" + e.sinAsesor().getId()).header("Authorization", laura)).andExpect(status().isNotFound());
        // El suyo sí
        mvc.perform(get("/api/clientes/" + e.deLaura().getId()).header("Authorization", laura)).andExpect(status().isOk());
    }

    @Test
    void ElAsistenteYLosNegociosTampocoEncuentranAlClienteAjeno() throws Exception {
        Escenario e = escenario("Asesor Asistente", true);
        UsuarioActual laura = actual(e.laura());

        // Asistente: ni por id ni por nombre
        assertThatThrownBy(() -> resolvedor.cliente(laura, String.valueOf(e.deCarlos().getId()))).isInstanceOf(ReferenciaException.class);
        assertThatThrownBy(() -> resolvedor.cliente(laura, "Cliente de Carlos")).isInstanceOf(ReferenciaException.class);
        assertThat(resolvedor.cliente(laura, "Cliente de Laura").getId()).isEqualTo(e.deLaura().getId());
        assertThat(resolvedor.cliente(actual(e.admin()), "Cliente de Carlos").getId()).isEqualTo(e.deCarlos().getId());

        // Un negocio no puede tener como comprador al cliente de otro asesor
        Inmueble inmueble = crearInmueble(e.inmobiliaria(), "ASE-2");
        var vendedor = crearPropietario(e.inmobiliaria(), e.laura(), "Vendedor", "v@ejemplo.test", TipoPersona.NATURAL, EstadoCivil.SOLTERO);
        assertThatThrownBy(() -> negocios.crear(laura, new NegocioService.Datos(inmueble.getId(), vendedor.getId(),
                e.deCarlos().getId(), null, false, HipotecaVigente.NO, null))).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void soloElAdministradorCambiaDeAsesorYSoloAUnaPersonaActivaDelPersonal() throws Exception {
        Escenario e = escenario("Asesor Reasignar", true);
        String id = String.valueOf(e.deCarlos().getId());

        mvc.perform(put("/api/clientes/" + id + "/asesor").header("Authorization", bearer(e.laura())).contentType(JSON)
                .content("{\"asesorId\":" + e.laura().getId() + "}")).andExpect(status().isForbidden());

        mvc.perform(put("/api/clientes/" + id + "/asesor").header("Authorization", bearer(e.admin())).contentType(JSON)
                        .content("{\"asesorId\":" + e.laura().getId() + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.asesorId").value(e.laura().getId()));
        mvc.perform(get("/api/clientes/" + id).header("Authorization", bearer(e.laura()))).andExpect(status().isOk());
        mvc.perform(get("/api/clientes/" + id).header("Authorization", bearer(e.carlos()))).andExpect(status().isNotFound());

        // A alguien de otra inmobiliaria no se puede
        Usuario ajeno = crearUsuario(crearInmobiliaria("Asesor Ajeno"), Rol.ASESOR);
        mvc.perform(put("/api/clientes/" + id + "/asesor").header("Authorization", bearer(e.admin())).contentType(JSON)
                .content("{\"asesorId\":" + ajeno.getId() + "}")).andExpect(status().isNotFound());
        // Dejarlo sin asesor
        mvc.perform(put("/api/clientes/" + id + "/asesor").header("Authorization", bearer(e.admin())).contentType(JSON)
                .content("{\"asesorId\":null}")).andExpect(status().isOk()).andExpect(jsonPath("$.asesorId").doesNotExist());
    }

    @Test
    void alDesactivarAUnAsesorSusClientesQuedanSinAsesorYNoSeBorraNada() throws Exception {
        Escenario e = escenario("Asesor Desactivar", true);

        mvc.perform(put("/api/usuarios/" + e.carlos().getId()).header("Authorization", bearer(e.admin())).contentType(JSON)
                .content("{\"activo\":false}")).andExpect(status().isOk());

        assertThat(clientes.findById(e.deCarlos().getId()).orElseThrow().getAsesorId()).isNull();
        assertThat(clientes.findById(e.deLaura().getId()).orElseThrow().getAsesorId()).isEqualTo(e.laura().getId());
        mvc.perform(get("/api/clientes").header("Authorization", bearer(e.admin()))).andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void elClienteNuevoQuedaConElAsesorQueLoRegistra() throws Exception {
        Escenario e = escenario("Asesor Nuevo", true);
        String json = mvc.perform(post("/api/clientes").header("Authorization", bearer(e.laura())).contentType(JSON)
                        .content("{\"nombre\":\"Nuevo\",\"ingresoFamiliar\":5000000,\"intencion\":\"COMPRAR\",\"autorizacionDatos\":true}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.asesorId").value(e.laura().getId()))
                .andReturn().getResponse().getContentAsString();
        assertThat(json).contains("Nuevo");
        mvc.perform(get("/api/clientes").header("Authorization", bearer(e.laura()))).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/clientes").header("Authorization", bearer(e.carlos()))).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void losAjustesSeGuardanYSoloLosCambiaElAdministrador() throws Exception {
        Escenario e = escenario("Asesor Ajustes", false);
        String actuales = mvc.perform(get("/api/parametros").header("Authorization", bearer(e.admin())))
                .andExpect(jsonPath("$.clientesPorAsesor").value(false)).andExpect(jsonPath("$.diasConOferta").value(2))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(put("/api/parametros").header("Authorization", bearer(e.laura())).contentType(JSON).content(actuales))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/parametros").header("Authorization", bearer(e.admin())).contentType(JSON)
                        .content(actuales.replaceAll("\"diasConOferta\":\\d+", "\"diasConOferta\":4")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.diasConOferta").value(4));
        // Una API que no conoce los campos nuevos no los pisa.
        mvc.perform(put("/api/parametros").header("Authorization", bearer(e.admin())).contentType(JSON)
                        .content(actuales.replaceAll(",\"diasConOferta\":\\d+", "").replaceAll(",\"clientesPorAsesor\":(true|false)", "")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.diasConOferta").value(4));
    }
}
