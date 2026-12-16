package co.predia.usuarios;

import co.predia.comun.web.ReglaNegocioException;
import co.predia.inmobiliaria.Inmobiliaria;
import co.predia.inmobiliaria.InmobiliariaRepository;
import co.predia.inmobiliaria.ParametrosInmobiliaria;
import co.predia.inmobiliaria.ParametrosInmobiliariaRepository;
import co.predia.inmobiliaria.Rol;
import co.predia.inmobiliaria.Usuario;
import co.predia.inmobiliaria.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

/**
 * Da de alta una inmobiliaria nueva con su primer administrador. El administrador queda SIN contraseña: recibe un enlace
 * (vigente 72 horas) para crearla, así que ninguna contraseña viaja por un comando, un correo o una variable de entorno.
 * Lo usan el primer arranque ({@link PrimerAdministrador}) y el comando de alta de clientes ({@link AltaInmobiliariaCli}).
 */
@Service
public class ServicioAltaInmobiliaria {

    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final InmobiliariaRepository inmobiliarias;
    private final ParametrosInmobiliariaRepository parametros;
    private final UsuarioRepository usuarios;
    private final ServicioInvitaciones invitaciones;

    public ServicioAltaInmobiliaria(InmobiliariaRepository inmobiliarias, ParametrosInmobiliariaRepository parametros,
                                    UsuarioRepository usuarios, ServicioInvitaciones invitaciones) {
        this.inmobiliarias = inmobiliarias;
        this.parametros = parametros;
        this.usuarios = usuarios;
        this.invitaciones = invitaciones;
    }

    public record Resultado(Long inmobiliariaId, String inmobiliaria, String adminEmail, String enlaceActivacion) {
    }

    @Transactional
    public Resultado crear(String nombre, String nit, String ciudad, String adminNombre, String adminEmail) {
        String email = validar(nombre, nit, adminNombre, adminEmail);
        String nitLimpio = nit == null || nit.isBlank() ? null : nit.strip();
        if (nitLimpio != null && inmobiliarias.findByNit(nitLimpio).isPresent()) {
            throw new ReglaNegocioException("Ya existe una inmobiliaria con el NIT " + nitLimpio + ".");
        }
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw new ReglaNegocioException("El correo " + email + " ya pertenece a otro usuario de " + co.predia.comun.Producto.NOMBRE + ".");
        }
        String nitFinal = nitLimpio != null ? nitLimpio : "SIN-NIT-" + java.util.UUID.randomUUID().toString().substring(0, 8);
        Inmobiliaria inmobiliaria = inmobiliarias.save(new Inmobiliaria(nombre.strip(), nitFinal,
                ciudad == null || ciudad.isBlank() ? "Bucaramanga" : ciudad.strip()));
        parametros.save(new ParametrosInmobiliaria(inmobiliaria.getId()));
        Usuario admin = usuarios.save(Usuario.invitado(inmobiliaria.getId(), adminNombre.strip(), email, Rol.ADMIN, null, null));
        ServicioInvitaciones.Emitida emitida = invitaciones.emitir(admin, null);
        return new Resultado(inmobiliaria.getId(), inmobiliaria.getNombre(), email, emitida.enlace());
    }

    /** Valida los datos de entrada y devuelve el correo normalizado. Lógica pura: no toca la base de datos. */
    static String validar(String nombre, String nit, String adminNombre, String adminEmail) {
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("Falta el nombre de la inmobiliaria.");
        }
        if (nombre.strip().length() > 150) {
            throw new ReglaNegocioException("El nombre de la inmobiliaria es demasiado largo (máximo 150 caracteres).");
        }
        if (nit != null && nit.strip().length() > 20) {
            throw new ReglaNegocioException("El NIT es demasiado largo (máximo 20 caracteres).");
        }
        if (adminNombre == null || adminNombre.isBlank()) {
            throw new ReglaNegocioException("Falta el nombre del administrador.");
        }
        if (adminEmail == null || !CORREO.matcher(adminEmail.strip()).matches()) {
            throw new ReglaNegocioException("El correo del administrador no es válido.");
        }
        return ServicioUsuarios.normalizar(adminEmail);
    }
}
