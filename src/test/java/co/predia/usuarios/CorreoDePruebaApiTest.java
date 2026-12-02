package co.predia.usuarios;

import co.predia.inmobiliaria.Inmobiliaria;
import co.predia.inmobiliaria.Rol;
import co.predia.inmobiliaria.Usuario;
import co.predia.soporte.PruebaIntegracion;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CorreoDePruebaApiTest extends PruebaIntegracion {

    @MockitoBean JavaMailSender correo;

    @Test
    void elAdministradorRecibeElCorreoDePruebaEnSuPropiaDireccion() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Correo Prueba");
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);

        mvc.perform(post("/api/usuarios/correo-de-prueba").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enviadoA").value(admin.getEmail()));

        ArgumentCaptor<SimpleMailMessage> enviado = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(correo).send(enviado.capture());
        assertThat(enviado.getValue().getTo()).containsExactly(admin.getEmail());
    }

    @Test
    void unAsesorNoPuedeUsarlo() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Correo Asesor");
        Usuario asesor = crearUsuario(inmobiliaria, Rol.ASESOR);

        mvc.perform(post("/api/usuarios/correo-de-prueba").header("Authorization", bearer(asesor)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(correo);
    }

    @Test
    void siElServidorDeCorreoFallaSeExplicaQueRevisarSinFiltrarLaConfiguracion() throws Exception {
        Inmobiliaria inmobiliaria = crearInmobiliaria("Inmobiliaria Correo Falla");
        Usuario admin = crearUsuario(inmobiliaria, Rol.ADMIN);
        doThrow(new MailSendException("535 usuario-secreto@proveedor.com clave incorrecta")).when(correo).send(any(SimpleMailMessage.class));

        mvc.perform(post("/api/usuarios/correo-de-prueba").header("Authorization", bearer(admin)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("MAIL_HOST")))
                .andExpect(content().string(not(containsString("usuario-secreto"))));
    }
}
