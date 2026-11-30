package co.predia.seguimiento;

import co.predia.clientes.Cliente;
import co.predia.clientes.Intencion;
import co.predia.credito.TipoTasa;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SeguimientoApiTest extends PruebaIntegracion {

    @Autowired JdbcTemplate jdbc;

    /** El cliente se crea «ahora» en la base; para probar los días sin contacto se retrasa su fecha de creación. */
    private void envejecer(Cliente c, int dias) {
        jdbc.update("UPDATE cliente SET creado_en = now() - make_interval(days => ?) WHERE id = ?", dias, c.getId());
    }

    private void ultimoContactoHace(Cliente c, int dias) {
        jdbc.update("UPDATE cliente SET ultimo_contacto_en = now() - make_interval(days => ?) WHERE id = ?", dias, c.getId());
    }

    private Inmueble disponible(Inmobiliaria inmobiliaria, String codigo, String precio, String ciudad) {
        Inmueble i = crearInmueble(inmobiliaria, codigo);
        i.setCiudad(ciudad);
        i.setBarrio("Cañaveral");
        i.setHabitaciones((short) 3);
        i.setPrecioVenta(new BigDecimal(precio));
        return inmuebles.save(i);
    }

    @Test
    void sinSesionNoSePuedeVerLaBandeja() throws Exception {
        mvc.perform(get("/api/seguimiento/hoy")).andExpect(status().isUnauthorized());
    }

    @Test
    void laBandejaSoloTraeALosQueYaLlevanDiasSinContactoYLosOrdenaPorUrgencia() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Bandeja");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Cliente reciente = crearCliente(inmobiliaria, asesor, "Reciente", "7500000", "90000000");
        Cliente viejo = crearCliente(inmobiliaria, asesor, "Viejo", "7500000", "90000000");
        Cliente conOferta = crearCliente(inmobiliaria, asesor, "ConOferta", "7500000", "90000000");
        Cliente comprado = crearCliente(inmobiliaria, asesor, "Comprado", "7500000", "90000000");
        envejecer(viejo, 5);
        envejecer(conOferta, 9);
        envejecer(comprado, 30);
        ultimoContactoHace(conOferta, 2);

        mvc.perform(put("/api/clientes/" + conOferta.getId() + "/seguimiento").header("Authorization", bearer(asesor))
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"CON_OFERTA\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/clientes/" + comprado.getId() + "/seguimiento").header("Authorization", bearer(asesor))
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"COMPRADO\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/seguimiento/hoy").header("Authorization", bearer(asesor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diasSinContacto").value(3))
                .andExpect(jsonPath("$.pendientes", hasSize(2)))
                .andExpect(jsonPath("$.pendientes[0].nombre").value("ConOferta"))
                .andExpect(jsonPath("$.pendientes[0].motivo").value("OFERTA_SIN_MOVIMIENTO"))
                .andExpect(jsonPath("$.pendientes[1].nombre").value("Viejo"))
                .andExpect(jsonPath("$.pendientes[1].motivo").value("SIN_PRIMER_MENSAJE"))
                .andExpect(jsonPath("$.resumen.NUEVO").value(1))
                .andExpect(jsonPath("$.resumen.CON_OFERTA").value(1));
        assertThat(reciente.getId()).isNotNull();
    }

    @Test
    void unClienteDeOtraInmobiliariaNoAparece() throws Exception {
        Inmobiliaria a = crearInmobiliaria("Inmobiliaria A");
        Inmobiliaria b = crearInmobiliaria("Inmobiliaria B");
        Usuario asesorA = crearUsuario(a, Rol.ASESOR);
        Usuario asesorB = crearUsuario(b, Rol.ASESOR);
        Cliente ajeno = crearCliente(b, asesorB, "Cliente de B", "7500000", "90000000");
        envejecer(ajeno, 10);

        mvc.perform(get("/api/seguimiento/hoy").header("Authorization", bearer(asesorA)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pendientes", hasSize(0)));
        mvc.perform(get("/api/clientes/" + ajeno.getId() + "/seguimiento").header("Authorization", bearer(asesorA)))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/seguimiento/clientes/" + ajeno.getId() + "/borrador").header("Authorization", bearer(asesorA)))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/clientes/" + ajeno.getId() + "/contactos").header("Authorization", bearer(asesorA))
                .contentType(MediaType.APPLICATION_JSON).content("{\"canal\":\"WHATSAPP\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void registrarUnContactoLoSacaDeLaBandejaYGuardaElHistorialConLosInmueblesOfrecidos() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Contacto");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Cliente cliente = crearCliente(inmobiliaria, asesor, "Lucía", "7500000", "90000000");
        envejecer(cliente, 6);
        Inmueble ofrecido = disponible(inmobiliaria, "OF-1", "250000000", "Floridablanca");

        mvc.perform(post("/api/clientes/" + cliente.getId() + "/contactos").header("Authorization", bearer(asesor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"canal\":\"WHATSAPP\",\"nota\":\"Quiere algo más grande\",\"inmueblesOfrecidos\":["
                                + ofrecido.getId() + "]}"))
                .andExpect(status().isCreated())
                // Escribirle por primera vez a un cliente nuevo lo pasa a «Conversando».
                .andExpect(jsonPath("$.estado").value("CONVERSANDO"))
                .andExpect(jsonPath("$.contactos", hasSize(1)))
                .andExpect(jsonPath("$.contactos[0].nota").value("Quiere algo más grande"))
                .andExpect(jsonPath("$.contactos[0].asesor").value(asesor.getNombre()))
                .andExpect(jsonPath("$.contactos[0].inmueblesOfrecidos[0].codigo").value("OF-1"));

        mvc.perform(get("/api/seguimiento/hoy").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.pendientes", hasSize(0)));
    }

    @Test
    void noSePuedeOfrecerUnInmuebleDeOtraInmobiliariaNiUnaFechaPasada() throws Exception {
        Inmobiliaria a = crearInmobiliaria("Inmobiliaria Oferta A");
        Inmobiliaria b = crearInmobiliaria("Inmobiliaria Oferta B");
        Usuario asesor = crearUsuario(a, Rol.ASESOR);
        Cliente cliente = crearCliente(a, asesor, "Lucía", "7500000", "90000000");
        Inmueble ajeno = crearInmueble(b, "AJ-1");

        mvc.perform(post("/api/clientes/" + cliente.getId() + "/contactos").header("Authorization", bearer(asesor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"canal\":\"WHATSAPP\",\"inmueblesOfrecidos\":[" + ajeno.getId() + "]}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/clientes/" + cliente.getId() + "/contactos").header("Authorization", bearer(asesor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"canal\":\"LLAMADA\",\"proximoContacto\":\"2020-01-01\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void posponerEscondeAlClienteYDescartarExigeElMotivo() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Posponer");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Cliente cliente = crearCliente(inmobiliaria, asesor, "Andrés", "7500000", "90000000");
        envejecer(cliente, 8);

        mvc.perform(post("/api/seguimiento/clientes/" + cliente.getId() + "/posponer").header("Authorization", bearer(asesor))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"dias\":3}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/seguimiento/hoy").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.pendientes", hasSize(0)));
        mvc.perform(post("/api/seguimiento/clientes/" + cliente.getId() + "/posponer").header("Authorization", bearer(asesor))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"dias\":0}"))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/clientes/" + cliente.getId() + "/seguimiento").header("Authorization", bearer(asesor))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"DESCARTADO\"}"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(put("/api/clientes/" + cliente.getId() + "/seguimiento").header("Authorization", bearer(asesor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"DESCARTADO\",\"motivoDescarte\":\"Compró en otro lado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DESCARTADO"))
                .andExpect(jsonPath("$.motivoDescarte").value("Compró en otro lado"));
    }

    @Test
    void elBorradorSoloOfreceInmueblesDisponiblesQueLeAlcanzanYNoLosRepite() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Borrador");
        crearTasa(inmobiliaria, "Banco Borrador", TipoTasa.NO_VIS, "0.12");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Cliente cliente = crearCliente(inmobiliaria, asesor, "Paola y Juan", "7500000", "90000000");
        Inmueble bueno = disponible(inmobiliaria, "BUE-1", "250000000", "Floridablanca");
        Inmueble caro = disponible(inmobiliaria, "CAR-1", "450000000", "Floridablanca");
        Inmueble vendido = disponible(inmobiliaria, "VEN-1", "240000000", "Floridablanca");
        vendido.setEstado(EstadoInmueble.VENDIDO);
        inmuebles.save(vendido);
        assertThat(caro.getId()).isNotNull();

        mvc.perform(post("/api/seguimiento/clientes/" + cliente.getId() + "/borrador").header("Authorization", bearer(asesor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sugerido").value(true))
                .andExpect(jsonPath("$.inmuebles", hasSize(1)))
                .andExpect(jsonPath("$.inmuebles[0].inmueble.codigo").value("BUE-1"))
                .andExpect(jsonPath("$.texto", containsString("Apto de prueba BUE-1")))
                .andExpect(jsonPath("$.texto", containsString("$250.000.000")))
                // Sin IA configurada en las pruebas, el texto sale de la plantilla.
                .andExpect(jsonPath("$.origen").value("PLANTILLA"));

        // Ya se le ofreció: el siguiente borrador no se lo repite y lo dice con franqueza.
        mvc.perform(post("/api/clientes/" + cliente.getId() + "/contactos").header("Authorization", bearer(asesor))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"canal\":\"WHATSAPP\",\"inmueblesOfrecidos\":[" + bueno.getId() + "]}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/seguimiento/clientes/" + cliente.getId() + "/borrador").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.inmuebles", hasSize(0)))
                .andExpect(jsonPath("$.aviso", containsString("ya se los ofreciste")));
    }

    @Test
    void sinUnaTasaVigenteElBorradorNoInventaInmuebles() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Sin Tasa");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Cliente cliente = crearCliente(inmobiliaria, asesor, "Sin Tasa", "7500000", "90000000");
        disponible(inmobiliaria, "ST-1", "100000000", "Floridablanca");

        mvc.perform(post("/api/seguimiento/clientes/" + cliente.getId() + "/borrador").header("Authorization", bearer(asesor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inmuebles", hasSize(0)))
                .andExpect(jsonPath("$.aviso", containsString("tasa vigente")));
    }

    @Test
    void elEnlaceDeWhatsappSoloExisteConUnCelularValido() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria WhatsApp");
        crearTasa(inmobiliaria, "Banco WhatsApp", TipoTasa.NO_VIS, "0.12");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Cliente sinCelular = crearCliente(inmobiliaria, asesor, "Sin Celular", "7500000", "90000000");
        Cliente conCelular = crearCliente(inmobiliaria, asesor, "Con Celular", "7500000", "90000000");
        conCelular.actualizarPerfil("Con Celular", null, "310 123 4567", conCelular.getIngresoFamiliar(),
                conCelular.getAhorro(), BigDecimal.ZERO, Intencion.COMPRAR, (short) 3, List.of(), "");
        clientes.save(conCelular);

        mvc.perform(post("/api/seguimiento/clientes/" + sinCelular.getId() + "/borrador").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.numeroWhatsapp").value(nullValue()))
                .andExpect(jsonPath("$.enlaceWhatsapp").value(nullValue()));
        mvc.perform(post("/api/seguimiento/clientes/" + conCelular.getId() + "/borrador").header("Authorization", bearer(asesor)))
                .andExpect(jsonPath("$.numeroWhatsapp").value("573101234567"))
                .andExpect(jsonPath("$.enlaceWhatsapp", startsWith("https://wa.me/573101234567?text=")));
    }

    @Test
    void alEliminarAlClienteSeBorraTambienSuHistorialDeContactos() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Supresion");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        Cliente cliente = crearCliente(inmobiliaria, asesor, "Para Borrar", "7500000", "90000000");
        mvc.perform(post("/api/clientes/" + cliente.getId() + "/contactos").header("Authorization", bearer(asesor))
                .contentType(MediaType.APPLICATION_JSON).content("{\"canal\":\"LLAMADA\",\"nota\":\"Dato personal\"}"))
                .andExpect(status().isCreated());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contacto_cliente WHERE cliente_id = ?", Integer.class,
                cliente.getId())).isEqualTo(1);

        mvc.perform(delete("/api/clientes/" + cliente.getId()).header("Authorization", bearer(asesor)))
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM contacto_cliente WHERE cliente_id = ?", Integer.class,
                cliente.getId())).isZero();
    }

    @Test
    void elAdministradorCambiaLosDiasSinContactoYLaBandejaLoRespeta() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Dias");
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);
        Cliente cliente = crearCliente(inmobiliaria, admin, "Reciente", "7500000", "90000000");
        envejecer(cliente, 2);

        mvc.perform(get("/api/seguimiento/hoy").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.pendientes", hasSize(0)));

        String parametrosActuales = mvc.perform(get("/api/parametros").header("Authorization", bearer(admin)))
                .andReturn().getResponse().getContentAsString();
        String conDosDias = parametrosActuales.replaceAll("\"diasSinContacto\":\\d+", "\"diasSinContacto\":2");
        mvc.perform(put("/api/parametros").header("Authorization", bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                .content(conDosDias)).andExpect(status().isOk()).andExpect(jsonPath("$.diasSinContacto").value(2));

        mvc.perform(get("/api/seguimiento/hoy").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.diasSinContacto").value(2))
                .andExpect(jsonPath("$.pendientes", hasSize(1)));
    }
}
