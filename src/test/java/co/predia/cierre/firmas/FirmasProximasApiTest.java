package co.predia.cierre.firmas;

import co.predia.cierre.negocio.EstadoCivil;
import co.predia.cierre.negocio.Negocio;
import co.predia.cierre.negocio.Propietario;
import co.predia.cierre.negocio.TipoPersona;
import co.predia.inmobiliaria.Inmobiliaria;
import co.predia.inmobiliaria.Rol;
import co.predia.inmobiliaria.Usuario;
import co.predia.inventario.Inmueble;
import co.predia.soporte.PruebaIntegracion;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FirmasProximasApiTest extends PruebaIntegracion {

    private Negocio negocio(Inmobiliaria inmobiliaria, Usuario asesor, String codigo, LocalDate fecha) {
        Inmueble inmueble = crearInmueble(inmobiliaria, codigo);
        Propietario propietario = crearPropietario(inmobiliaria, asesor, "Vendedor " + codigo, "v-" + codigo + "@ejemplo.test",
                TipoPersona.NATURAL, EstadoCivil.SOLTERO);
        return crearNegocio(inmobiliaria, asesor, inmueble, propietario, fecha);
    }

    @Test
    void sinSesionNoHayAcceso() throws Exception {
        mvc.perform(get("/api/firmas-proximas")).andExpect(status().isUnauthorized());
    }

    @Test
    void ordenaPorGrupoYFechaYCuentaLosDiasEnLaHoraDeColombia() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Firmas");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        negocio(inmobiliaria, asesor, "SIN", null);
        negocio(inmobiliaria, asesor, "LEJOS", hoy().plusDays(20));
        negocio(inmobiliaria, asesor, "CERCA", hoy().plusDays(3));
        negocio(inmobiliaria, asesor, "PASADA", hoy().minusDays(2));

        mvc.perform(get("/api/firmas-proximas").header("Authorization", bearer(asesor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.negociosAbiertos").value(4))
                .andExpect(jsonPath("$.firmas", hasSize(4)))
                .andExpect(jsonPath("$.firmas[0].grupo").value("FECHA_VENCIDA"))
                .andExpect(jsonPath("$.firmas[0].diasRestantes").value(-2))
                .andExpect(jsonPath("$.firmas[1].grupo").value("ESTA_SEMANA"))
                .andExpect(jsonPath("$.firmas[1].diasRestantes").value(3))
                .andExpect(jsonPath("$.firmas[2].grupo").value("MAS_ADELANTE"))
                .andExpect(jsonPath("$.firmas[2].diasRestantes").value(20))
                .andExpect(jsonPath("$.firmas[3].grupo").value("SIN_FECHA"))
                .andExpect(jsonPath("$.firmas[3].diasRestantes").doesNotExist())
                // Un negocio recién creado tiene todos sus documentos pendientes: ninguno está listo para firmar.
                .andExpect(jsonPath("$.firmas[1].listoParaFirmar").value(false))
                .andExpect(jsonPath("$.firmas[1].pendientes").isNotEmpty())
                .andExpect(jsonPath("$.firmas[1].propietarioConWhatsapp").value(true))
                .andExpect(jsonPath("$.requierenAtencion").value(2))
                .andExpect(jsonPath("$.sinFecha").value(1))
                .andExpect(jsonPath("$.listosParaFirmar").value(0));
    }

    @Test
    void elAsesorSoloVeSusNegociosYElAdministradorVeTodos() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Firmas Roles");
        Usuario asesorA = crearUsuario(inmobiliaria, Rol.ASESOR);
        Usuario asesorB = crearUsuario(inmobiliaria, Rol.ASESOR);
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);
        negocio(inmobiliaria, asesorA, "DE-A", hoy().plusDays(2));
        negocio(inmobiliaria, asesorB, "DE-B", hoy().plusDays(4));

        mvc.perform(get("/api/firmas-proximas").header("Authorization", bearer(asesorA)))
                .andExpect(jsonPath("$.firmas", hasSize(1)))
                .andExpect(jsonPath("$.firmas[0].propietario").value("Vendedor DE-A"));
        mvc.perform(get("/api/firmas-proximas").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.firmas", hasSize(2)))
                .andExpect(jsonPath("$.firmas[0].propietario").value("Vendedor DE-A"))
                .andExpect(jsonPath("$.firmas[1].propietario").value("Vendedor DE-B"));
    }

    @Test
    void unNegocioDeOtraInmobiliariaNuncaAparece() throws Exception {
        Inmobiliaria a = crearInmobiliaria("Inmobiliaria Firmas A");
        Inmobiliaria b = crearInmobiliaria("Inmobiliaria Firmas B");
        Usuario adminA = crearUsuario(a, Rol.ADMIN);
        Usuario asesorB = crearUsuario(b, Rol.ASESOR);
        negocio(b, asesorB, "AJENO", hoy().plusDays(1));

        mvc.perform(get("/api/firmas-proximas").header("Authorization", bearer(adminA)))
                .andExpect(jsonPath("$.firmas", hasSize(0)));
    }
}
