package co.predia.usuarios;

import co.predia.inmobiliaria.Rol;
import co.predia.inmobiliaria.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * En una instalación nueva (sin ningún ADMIN), crea la inmobiliaria y su primer administrador a partir de las variables
 * PREDIA_ADMIN_* y PREDIA_INMOBILIARIA_*. El administrador queda sin contraseña y el enlace para crearla se escribe una
 * sola vez en el log: así no hay ninguna contraseña en variables de entorno. Si ya hay un ADMIN, no hace nada.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class PrimerAdministrador implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PrimerAdministrador.class);

    private final UsuarioRepository usuarios;
    private final ServicioAltaInmobiliaria altas;
    private final PropiedadesUsuarios propiedades;

    public PrimerAdministrador(UsuarioRepository usuarios, ServicioAltaInmobiliaria altas,
                               PropiedadesUsuarios propiedades) {
        this.usuarios = usuarios;
        this.altas = altas;
        this.propiedades = propiedades;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        crearSiHaceFalta();
    }

    /** Devuelve el enlace de activación si creó al administrador, o null si no hizo nada. */
    @Transactional
    public String crearSiHaceFalta() {
        PropiedadesUsuarios.PrimerAdmin datos = propiedades.primerAdmin();
        if (usuarios.countByRol(Rol.ADMIN) > 0) {
            return null;
        }
        if (datos == null || !datos.definido()) {
            log.warn("No hay ningún administrador. Define PREDIA_ADMIN_EMAIL, PREDIA_ADMIN_NOMBRE y "
                    + "PREDIA_INMOBILIARIA_NOMBRE (o activa la demo) para poder entrar a " + co.predia.comun.Producto.NOMBRE + ".");
            return null;
        }
        if (usuarios.existsByEmailIgnoreCase(ServicioUsuarios.normalizar(datos.email()))) {
            log.warn("No se creó el primer administrador: el correo ya pertenece a otro usuario.");
            return null;
        }
        var alta = altas.crear(datos.inmobiliaria(), datos.nit(), datos.ciudad(), datos.nombre(), datos.email());
        log.warn("Se creó el primer administrador de {}. Para crear su contraseña, abre este enlace antes de 72 horas "
                + "(no se volverá a mostrar): {}", alta.inmobiliaria(), alta.enlaceActivacion());
        return alta.enlaceActivacion();
    }
}
