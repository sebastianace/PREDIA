package co.predia.comun.ia;

import co.predia.soporte.PruebaIntegracion;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SaludApiTest extends PruebaIntegracion {

    @Test
    void laSaludEsPublicaYNoRevelaNada() throws Exception {
        mvc.perform(get("/api/sistema/salud"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ok"))
                // Solo el estado: ni versiones, ni nombres de base de datos, ni usuarios.
                .andExpect(content().string(not(containsString("postgres"))))
                .andExpect(jsonPath("$.length()").value(1));
    }
}
