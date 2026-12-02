package co.predia.cierre.negocio;

import co.predia.comun.seguridad.UsuarioActual;
import co.predia.comun.web.RecursoNoEncontradoException;
import co.predia.inmobiliaria.Rol;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** La regla pura de quién ve qué negocio (sin base de datos). */
class AccesoNegociosTest {

    private static final long TENANT = 1L;
    private final NegocioRepository repositorio = mock(NegocioRepository.class);
    private final AccesoNegocios acceso = new AccesoNegocios(repositorio);

    private static UsuarioActual usuario(long id, Rol rol, long inmobiliaria) {
        return new UsuarioActual(id, inmobiliaria, "Usuario " + id, "u" + id + "@prueba.test", rol);
    }

    private static Negocio negocio(long id, long asesor, long inmobiliaria) {
        Negocio n = new Negocio(inmobiliaria, 10L, asesor);
        ReflectionTestUtils.setField(n, "id", id);
        return n;
    }

    @Test
    void unAsesorSoloVeSusNegociosYElAdministradorVeTodos() {
        Negocio deAna = negocio(1, 5, TENANT);
        assertThat(acceso.puedeVer(usuario(5, Rol.ASESOR, TENANT), deAna)).isTrue();
        assertThat(acceso.puedeVer(usuario(6, Rol.ASESOR, TENANT), deAna)).isFalse();
        assertThat(acceso.puedeVer(usuario(9, Rol.ADMIN, TENANT), deAna)).isTrue();
    }

    @Test
    void nadieVeUnNegocioDeOtraInmobiliariaNiSiEsAdministrador() {
        Negocio ajeno = negocio(1, 5, 2L);
        assertThat(acceso.puedeVer(usuario(9, Rol.ADMIN, TENANT), ajeno)).isFalse();
        assertThat(acceso.puedeVer(usuario(5, Rol.ASESOR, TENANT), ajeno)).isFalse();
    }

    @Test
    void unNegocioEliminadoSoloLoVeElAdministrador() {
        Negocio eliminado = negocio(1, 5, TENANT);
        eliminado.archivar(9L, Instant.now());
        assertThat(acceso.puedeVer(usuario(5, Rol.ASESOR, TENANT), eliminado)).isFalse();
        assertThat(acceso.puedeVer(usuario(9, Rol.ADMIN, TENANT), eliminado)).isTrue();
    }

    @Test
    void unPropietarioVeSoloLosNegociosDondeEsElVendedorYUnCompradorNinguno() {
        Negocio n = negocio(1, 5, TENANT); // el vendedor del negocio de prueba es el propietario 10 (ver negocio())
        ReflectionTestUtils.setField(n, "propietarioId", 77L);
        UsuarioActual suyo = new UsuarioActual(7L, TENANT, "Vendedor", "v@prueba.test", Rol.PROPIETARIO, 77L, null);
        UsuarioActual otro = new UsuarioActual(8L, TENANT, "Otro", "o@prueba.test", Rol.PROPIETARIO, 78L, null);
        assertThat(acceso.puedeVer(suyo, n)).isTrue();
        assertThat(acceso.puedeVer(otro, n)).isFalse();
        n.archivar(9L, Instant.now());
        assertThat(acceso.puedeVer(suyo, n)).as("uno eliminado ya no se ve").isFalse();
        assertThat(acceso.puedeVer(usuario(9, Rol.COMPRADOR, TENANT), negocio(2, 5, TENANT))).isFalse();
    }

    @Test
    void unNegocioFueraDeAlcanceRespondeIgualQueUnoQueNoExiste() {
        when(repositorio.findByIdAndInmobiliariaId(1L, TENANT)).thenReturn(java.util.Optional.of(negocio(1, 5, TENANT)));
        when(repositorio.findByIdAndInmobiliariaId(2L, TENANT)).thenReturn(java.util.Optional.empty());
        UsuarioActual otro = usuario(6, Rol.ASESOR, TENANT);

        assertThatThrownBy(() -> acceso.obtener(otro, 1L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> acceso.obtener(otro, 2L)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
