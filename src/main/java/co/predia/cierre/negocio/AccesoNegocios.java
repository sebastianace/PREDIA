package co.predia.cierre.negocio;

import co.predia.comun.seguridad.UsuarioActual;
import co.predia.comun.web.RecursoNoEncontradoException;
import co.predia.inmobiliaria.Rol;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * LA regla de quién puede ver a qué negocio. Toda lectura de un negocio a nombre de un usuario del personal pasa por aquí:
 * <ul>
 *   <li>Siempre dentro de su inmobiliaria: un negocio de otra responde «no existe».</li>
 *   <li>Un ASESOR solo ve los negocios que él abrió; el ADMIN ve todos.</li>
 *   <li>Un PROPIETARIO (portal) ve solo los negocios donde él es el vendedor.</li>
 *   <li>Un negocio «eliminado» (archivado) solo lo ve el ADMIN, para poder recuperarlo.</li>
 * </ul>
 * Uno fuera de alcance responde igual que uno que no existe. Una prueba ({@code ReglaDeAccesoANegociosTest}) impide que el
 * código nuevo lea negocios por otro camino.
 */
@Component
public class AccesoNegocios {

    private final NegocioRepository negocios;

    public AccesoNegocios(NegocioRepository negocios) {
        this.negocios = negocios;
    }

    public boolean puedeVer(UsuarioActual usuario, Negocio negocio) {
        if (!negocio.getInmobiliariaId().equals(usuario.inmobiliariaId())) {
            return false;
        }
        if (usuario.rol() == Rol.ADMIN) {
            return true;
        }
        if (usuario.rol() == Rol.PROPIETARIO) {
            return !negocio.isArchivado() && usuario.propietarioId() != null
                    && Objects.equals(negocio.getPropietarioId(), usuario.propietarioId());
        }
        return usuario.rol() == Rol.ASESOR && !negocio.isArchivado() && Objects.equals(negocio.getAsesorId(), usuario.id());
    }

    public Optional<Negocio> buscar(UsuarioActual usuario, Long id) {
        return negocios.findByIdAndInmobiliariaId(id, usuario.inmobiliariaId()).filter(n -> puedeVer(usuario, n));
    }

    public Negocio obtener(UsuarioActual usuario, Long id) {
        return buscar(usuario, id).orElseThrow(() -> new RecursoNoEncontradoException("Negocio", id));
    }

    /** Los negocios que el usuario ve (los más recientes primero); {@code estado} nulo = todos los estados. */
    public List<Negocio> listar(UsuarioActual usuario, EstadoNegocio estado, boolean eliminados) {
        List<Negocio> todos = estado == null ? negocios.findByInmobiliariaIdOrderByCreadoEnDesc(usuario.inmobiliariaId())
                : negocios.findByInmobiliariaIdAndEstadoOrderByCreadoEnDesc(usuario.inmobiliariaId(), estado);
        return todos.stream().filter(n -> n.isArchivado() == eliminados).filter(n -> puedeVer(usuario, n)).toList();
    }
}
