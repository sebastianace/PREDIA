package co.predia.comun.web;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.ProblemDetail;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.assertj.core.api.Assertions.assertThat;

class ManejadorErroresTest {

    @Test
    void unaRutaQueNoExisteRespondeNoEncontradoYNoErrorDelServidor() {
        ManejadorErrores manejador = new ManejadorErrores();

        ProblemDetail porRecurso = manejador.rutaInexistente(new NoResourceFoundException(HttpMethod.GET, "v3/api-docs"));
        ProblemDetail porRuta = manejador.rutaInexistente(new NoHandlerFoundException("GET", "/nada", null));

        assertThat(porRecurso.getStatus()).isEqualTo(404);
        assertThat(porRuta.getStatus()).isEqualTo(404);
        assertThat(porRecurso.getDetail()).doesNotContain("inesperado");
    }
}
