package co.predia.usuarios;

import co.predia.comun.web.ReglaNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Comando para dar de alta a una inmobiliaria cliente: crea la inmobiliaria y a su administrador (sin contraseña), escribe
 * el enlace para que cree la suya y termina. No hace nada si no se pide con {@code --predia.alta.activa=true}.
 * Se usa con scripts/alta-inmobiliaria.sh.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class AltaInmobiliariaCli implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AltaInmobiliariaCli.class);

    private final Environment entorno;
    private final ServicioAltaInmobiliaria altas;
    private final ApplicationContext contexto;

    public AltaInmobiliariaCli(Environment entorno, ServicioAltaInmobiliaria altas, ApplicationContext contexto) {
        this.entorno = entorno;
        this.altas = altas;
        this.contexto = contexto;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!entorno.getProperty("predia.alta.activa", Boolean.class, false)) {
            return;
        }
        int codigo = 0;
        try {
            var r = altas.crear(entorno.getProperty("predia.alta.nombre"), entorno.getProperty("predia.alta.nit"),
                    entorno.getProperty("predia.alta.ciudad"), entorno.getProperty("predia.alta.admin-nombre"),
                    entorno.getProperty("predia.alta.admin-email"));
            // Se escribe con System.out para que lo vea quien ejecuta el comando; el enlace no queda en los logs.
            System.out.println();
            System.out.println("=== Inmobiliaria creada: " + r.inmobiliaria() + " ===");
            System.out.println("Administrador: " + r.adminEmail());
            System.out.println("Enlace para crear su contraseña (vale 72 horas, una sola vez): " + r.enlaceActivacion());
            System.out.println();
        } catch (ReglaNegocioException e) {
            System.err.println("No se creó la inmobiliaria: " + e.getMessage());
            codigo = 1;
        } catch (RuntimeException e) {
            log.error("No se pudo crear la inmobiliaria: {}", e.getClass().getSimpleName());
            codigo = 2;
        }
        int salida = codigo;
        System.exit(SpringApplication.exit(contexto, () -> salida));
    }
}
