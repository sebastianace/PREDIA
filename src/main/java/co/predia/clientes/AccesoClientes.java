package co.predia.clientes;

import co.predia.comun.seguridad.UsuarioActual;
import co.predia.comun.web.RecursoNoEncontradoException;
import co.predia.inmobiliaria.ParametrosInmobiliaria;
import co.predia.inmobiliaria.ParametrosInmobiliariaRepository;
import co.predia.inmobiliaria.Rol;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * LA regla de quién puede ver a qué cliente. Toda lectura de un cliente a nombre de un usuario pasa por aquí:
 * <ul>
 *   <li>Siempre dentro de su inmobiliaria: un cliente de otra responde «no existe».</li>
 *   <li>Si la inmobiliaria trabaja con «cada asesor ve sus clientes», un ASESOR solo ve los suyos (los «sin asesor» no
 *       son de nadie); el ADMIN ve todos. Si no, todos ven todos, como siempre.</li>
 * </ul>
 * Un cliente fuera de alcance responde igual que uno que no existe, para no revelar que está. Una prueba
 * ({@code ReglaDeAccesoAClientesTest}) impide que el código nuevo lea clientes por otro camino.
 */
@Component
public class AccesoClientes {

    private final ClienteRepository clientes;
    private final ParametrosInmobiliariaRepository parametros;

    public AccesoClientes(ClienteRepository clientes, ParametrosInmobiliariaRepository parametros) {
        this.clientes = clientes;
        this.parametros = parametros;
    }

    /** ¿Este usuario está limitado a sus propios clientes? Solo un ASESOR, y solo si la inmobiliaria lo decidió así. */
    public boolean restringido(UsuarioActual usuario) {
        return usuario.rol() == Rol.ASESOR && parametros.findById(usuario.inmobiliariaId())
                .map(ParametrosInmobiliaria::isClientesPorAsesor).orElse(false);
    }

    public boolean puedeVer(UsuarioActual usuario, Cliente cliente) {
        return cliente.getInmobiliariaId().equals(usuario.inmobiliariaId())
                && (!restringido(usuario) || Objects.equals(cliente.getAsesorId(), usuario.id()));
    }

    public Optional<Cliente> buscar(UsuarioActual usuario, Long id) {
        return clientes.findByIdAndInmobiliariaId(id, usuario.inmobiliariaId()).filter(c -> puedeVer(usuario, c));
    }

    public Cliente obtener(UsuarioActual usuario, Long id) {
        return buscar(usuario, id).orElseThrow(() -> new RecursoNoEncontradoException("Cliente", id));
    }

    /** Los clientes que el usuario puede ver, por nombre. */
    public List<Cliente> listar(UsuarioActual usuario) {
        return restringido(usuario)
                ? clientes.findByInmobiliariaIdAndAsesorIdOrderByNombreAsc(usuario.inmobiliariaId(), usuario.id())
                : clientes.findByInmobiliariaIdOrderByNombreAsc(usuario.inmobiliariaId());
    }
}
