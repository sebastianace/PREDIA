package co.predia.inventario.importacion;

import co.predia.inmobiliaria.Inmobiliaria;
import co.predia.inmobiliaria.Rol;
import co.predia.inmobiliaria.Usuario;
import co.predia.soporte.PruebaIntegracion;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ImportacionInmueblesApiTest extends PruebaIntegracion {

    private static final String CABECERA = "codigo;titulo;tipo;operacion;direccion;barrio;area_m2;precio\n";

    private static MockMultipartFile csv(String texto) {
        return new MockMultipartFile("archivo", "inventario.csv", "text/csv", texto.getBytes(StandardCharsets.UTF_8));
    }

    private org.springframework.test.web.servlet.ResultActions subir(Usuario u, MockMultipartFile f, boolean confirmar) throws Exception {
        return mvc.perform(multipart("/api/inmuebles/importar").file(f).param("confirmar", String.valueOf(confirmar))
                .header("Authorization", bearer(u)));
    }

    @Test
    void sinSesionNoHayAcceso() throws Exception {
        mvc.perform(multipart("/api/inmuebles/importar").file(csv(CABECERA))).andExpect(status().isUnauthorized());
    }

    @Test
    void laVistaPreviaRevisaTodoSinGuardarNada() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Importar Previa");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);

        subir(asesor, csv(CABECERA + "A1;Apto uno;apartamento;venta;Calle 1;Cabecera;60;$200.000.000\n"
                + "A2;Casa dos;casa;castillo;Calle 2;Lagos;90;300000000\n"), false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFilas").value(2))
                .andExpect(jsonPath("$.validas").value(1))
                .andExpect(jsonPath("$.conErrores").value(1))
                .andExpect(jsonPath("$.importado").value(false))
                .andExpect(jsonPath("$.filas[1].numero").value(3))
                .andExpect(jsonPath("$.filas[1].errores[0]", containsString("operacion")));

        assertThat(inmuebles.findByInmobiliariaIdOrderByTituloAsc(inmobiliaria.getId())).isEmpty();
    }

    @Test
    void alConfirmarImportaTodosLosInmueblesConSusDatos() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Importar Todo");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);

        subir(asesor, csv(CABECERA + "A1;Apto uno;apartamento;venta;Calle 1;Cabecera;60;$200.000.000\n"
                + "A2;Casa dos;casa;arriendo;Calle 2;Lagos;90,5;2.500.000\n"), true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importado").value(true))
                .andExpect(jsonPath("$.creados").value(2));

        var guardados = inmuebles.findByInmobiliariaIdOrderByTituloAsc(inmobiliaria.getId());
        assertThat(guardados).hasSize(2);
        var uno = guardados.stream().filter(i -> i.getCodigo().equals("A1")).findFirst().orElseThrow();
        assertThat(uno.getPrecioVenta()).isEqualByComparingTo("200000000");
        assertThat(uno.getCiudad()).as("sin columna de ciudad usa la de la inmobiliaria").isEqualTo("Bucaramanga");
        var dos = guardados.stream().filter(i -> i.getCodigo().equals("A2")).findFirst().orElseThrow();
        assertThat(dos.getCanonArriendo()).isEqualByComparingTo("2500000");
        assertThat(dos.getAreaM2()).isEqualByComparingTo("90.5");

        mvc.perform(get("/api/inmuebles").header("Authorization", bearer(asesor))).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void siUnaFilaTieneErrorNoSeImportaNadaDeNada() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Importar Nada");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);

        subir(asesor, csv(CABECERA + "A1;Apto uno;apartamento;venta;Calle 1;Cabecera;60;200000000\n"
                + "A2;;casa;venta;Calle 2;Lagos;90;300000000\n"), true)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("No se importó nada")));

        assertThat(inmuebles.findByInmobiliariaIdOrderByTituloAsc(inmobiliaria.getId())).isEmpty();
    }

    @Test
    void rechazaCodigosRepetidosEnElArchivoOYaExistentesPeroNoLosDeOtraInmobiliaria() throws Exception {
        Inmobiliaria a = crearInmobiliaria("Inmobiliaria Importar A");
        Inmobiliaria b = crearInmobiliaria("Inmobiliaria Importar B");
        Usuario asesorA = crearUsuario(a, Rol.ASESOR);
        crearInmueble(a, "YA-EXISTE");
        crearInmueble(b, "DE-OTRA");

        subir(asesorA, csv(CABECERA + "YA-EXISTE;Uno;casa;venta;C 1;B;50;1000000\n"
                + "NUEVO;Dos;casa;venta;C 2;B;50;1000000\n"
                + "nuevo;Tres;casa;venta;C 3;B;50;1000000\n"
                + "DE-OTRA;Cuatro;casa;venta;C 4;B;50;1000000\n"), false)
                .andExpect(jsonPath("$.validas").value(2))
                .andExpect(jsonPath("$.filas[0].errores[0]", containsString("ya existe")))
                .andExpect(jsonPath("$.filas[2].errores[0]", containsString("repetido")))
                .andExpect(jsonPath("$.filas[3].errores", hasSize(0)));
    }

    @Test
    void entiendeUnCsvDeExcelEnWindows1252ConTildes() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Importar Tildes");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);
        String texto = CABECERA + "A1;Apto Cañaveral;apartamento;venta;Calle 1;Cañaveral;60;200000000\n";
        var archivo = new MockMultipartFile("archivo", "x.csv", "text/csv", texto.getBytes(Charset.forName("windows-1252")));

        subir(asesor, archivo, true).andExpect(status().isOk());

        assertThat(inmuebles.findByInmobiliariaIdOrderByTituloAsc(inmobiliaria.getId()).get(0).getBarrio()).isEqualTo("Cañaveral");
    }

    @Test
    void explicaQueHacerConUnXlsxYConColumnasQueFaltan() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Importar Errores");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);

        subir(asesor, new MockMultipartFile("archivo", "x.xlsx", "application/octet-stream", new byte[]{'P', 'K', 3, 4, 0, 0}), false)
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.detail", containsString("CSV UTF-8")));
        subir(asesor, csv("codigo;titulo\nA;B\n"), false)
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.detail", containsString("Faltan columnas obligatorias")));
        subir(asesor, csv(""), false).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void laPlantillaSeDescargaYSeImportaTalCual() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Importar Plantilla");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);

        byte[] plantilla = mvc.perform(get("/api/inmuebles/importar/plantilla").header("Authorization", bearer(asesor)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn().getResponse().getContentAsByteArray();

        subir(asesor, new MockMultipartFile("archivo", "plantilla.csv", "text/csv", plantilla), true)
                .andExpect(status().isOk()).andExpect(jsonPath("$.creados").value(2));
    }
}
