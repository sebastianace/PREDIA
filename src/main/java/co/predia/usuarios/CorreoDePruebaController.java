package co.predia.usuarios;

import co.predia.comun.seguridad.SesionActual;
import co.predia.comun.seguridad.UsuarioActual;
import co.predia.comun.web.ReglaNegocioException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import co.predia.marca.EnviadorCorreo;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Para que el administrador compruebe que el correo quedó bien configurado (servidor, usuario, clave y remitente) sin
 * esperar a que falle una invitación. Solo ADMIN (lo exige {@code /api/usuarios/**}) y solo escribe a su propia dirección.
 */
@RestController
@RequestMapping("/api/usuarios/correo-de-prueba")
@Tag(name = "Usuarios")
public class CorreoDePruebaController {

    private static final Logger log = LoggerFactory.getLogger(CorreoDePruebaController.class);

    private final EnviadorCorreo enviador;
    private final PropiedadesUsuarios propiedades;
    private final SesionActual sesion;

    public CorreoDePruebaController(EnviadorCorreo enviador, PropiedadesUsuarios propiedades, SesionActual sesion) {
        this.enviador = enviador;
        this.propiedades = propiedades;
        this.sesion = sesion;
    }

    @PostMapping
    @Operation(summary = "Envía un correo de prueba a la dirección del propio administrador")
    public Respuesta enviar() {
        UsuarioActual admin = sesion.usuario();
        EnviadorCorreo.Mensaje m = new EnviadorCorreo.Mensaje(propiedades.remitente(), null, admin.email(),
                "Prueba de correo de " + co.predia.comun.Producto.NOMBRE, "Hola, " + admin.nombre() + ":\n\nSi lees este mensaje, el correo de "
                + co.predia.comun.Producto.NOMBRE + " está bien configurado: las invitaciones y los recordatorios van a llegar.\n\n" + co.predia.comun.Producto.NOMBRE);
        try {
            enviador.enviar(admin.inmobiliariaId(), m);
        } catch (Exception e) {
            // No se escribe el mensaje de la excepción: puede traer el servidor o el usuario de la cuenta de correo.
            log.warn("Falló el correo de prueba: {}", e.getClass().getSimpleName());
            throw new ReglaNegocioException("No se pudo enviar el correo de prueba. Revisa MAIL_HOST, MAIL_PORT, "
                    + "MAIL_USUARIO, MAIL_CLAVE y PREDIA_CORREO_REMITENTE (el remitente debe ser de un dominio verificado "
                    + "en tu proveedor de correo).");
        }
        return new Respuesta(admin.email());
    }

    public record Respuesta(String enviadoA) {
    }
}
