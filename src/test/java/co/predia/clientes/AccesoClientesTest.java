package co.predia.clientes;

import co.predia.comun.seguridad.UsuarioActual;
import co.predia.inmobiliaria.ParametrosInmobiliaria;
import co.predia.inmobiliaria.ParametrosInmobiliariaRepository;
import co.predia.inmobiliaria.Rol;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccesoClientesTest {

    private static final Long INMOBILIARIA = 1L;
    private static final Long LAURA = 10L, CARLOS = 11L, ADMIN = 12L;

    private final ClienteRepository clientes = mock(ClienteRepository.class);
    private final ParametrosInmobiliariaRepository parametros = mock(ParametrosInmobiliariaRepository.class);
    private final AccesoClientes acceso = new AccesoClientes(clientes, parametros);

    private static UsuarioActual usuario(Long id, Rol rol, Long inmobiliaria) {
        return new UsuarioActual(id, inmobiliaria, "Usuario " + id, "u" + id + "@x.co", rol);
    }

    private static Cliente cliente(Long id, Long inmobiliaria, Long asesor) {
        Cliente c = new Cliente(inmobiliaria, asesor == null ? 99L : asesor);
        ReflectionTestUtils.setField(c, "id", id);
        c.asignarAsesor(asesor);
        return c;
    }

    private void parametro(boolean porAsesor) {
        ParametrosInmobiliaria p = new ParametrosInmobiliaria(INMOBILIARIA);
        p.actualizar(p.getPctCuotaMaxIngreso(), p.getPctCuotaInicial(), p.getPctCuotaInicialVis(), p.getPlazoDefaultAnios(),
                p.getDiasAlertaVencimiento(), List.of(), p.getUmbralSimilitudRag(), null, null, null, porAsesor);
        when(parametros.findById(INMOBILIARIA)).thenReturn(Optional.of(p));
    }

    @Test
    void porDefectoTodosVenTodosLosClientesDeSuInmobiliaria() {
        parametro(false);
        Cliente deCarlos = cliente(1L, INMOBILIARIA, CARLOS);
        assertThat(acceso.puedeVer(usuario(LAURA, Rol.ASESOR, INMOBILIARIA), deCarlos)).isTrue();
        assertThat(acceso.restringido(usuario(LAURA, Rol.ASESOR, INMOBILIARIA))).isFalse();
    }

    @Test
    void conClientesPorAsesorUnAsesorSoloVeLosSuyos() {
        parametro(true);
        var laura = usuario(LAURA, Rol.ASESOR, INMOBILIARIA);
        assertThat(acceso.puedeVer(laura, cliente(1L, INMOBILIARIA, LAURA))).isTrue();
        assertThat(acceso.puedeVer(laura, cliente(2L, INMOBILIARIA, CARLOS))).isFalse();
    }

    @Test
    void unClienteSinAsesorNoEsDeNingunAsesorPeroElAdministradorLoVe() {
        parametro(true);
        Cliente huerfano = cliente(3L, INMOBILIARIA, null);
        assertThat(acceso.puedeVer(usuario(LAURA, Rol.ASESOR, INMOBILIARIA), huerfano)).isFalse();
        assertThat(acceso.puedeVer(usuario(ADMIN, Rol.ADMIN, INMOBILIARIA), huerfano)).isTrue();
    }

    @Test
    void elAdministradorSiempreVeTodosLosDeSuInmobiliariaPeroNuncaLosDeOtra() {
        parametro(true);
        var admin = usuario(ADMIN, Rol.ADMIN, INMOBILIARIA);
        assertThat(acceso.puedeVer(admin, cliente(1L, INMOBILIARIA, CARLOS))).isTrue();
        assertThat(acceso.puedeVer(admin, cliente(9L, 2L, CARLOS))).as("otra inmobiliaria").isFalse();
    }

    @Test
    void unClienteFueraDeAlcanceResponde_noExiste_igualQueUnoInexistente() {
        parametro(true);
        var laura = usuario(LAURA, Rol.ASESOR, INMOBILIARIA);
        when(clientes.findByIdAndInmobiliariaId(2L, INMOBILIARIA)).thenReturn(Optional.of(cliente(2L, INMOBILIARIA, CARLOS)));
        when(clientes.findByIdAndInmobiliariaId(404L, INMOBILIARIA)).thenReturn(Optional.empty());

        assertThat(acceso.buscar(laura, 2L)).isEmpty();
        assertThat(acceso.buscar(laura, 404L)).isEmpty();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> acceso.obtener(laura, 2L))
                .isInstanceOf(co.predia.comun.web.RecursoNoEncontradoException.class);
    }

    @Test
    void listarUsaLaConsultaDelAsesorSoloCuandoEstaRestringido() {
        parametro(true);
        acceso.listar(usuario(LAURA, Rol.ASESOR, INMOBILIARIA));
        verify(clientes).findByInmobiliariaIdAndAsesorIdOrderByNombreAsc(INMOBILIARIA, LAURA);

        acceso.listar(usuario(ADMIN, Rol.ADMIN, INMOBILIARIA));
        verify(clientes).findByInmobiliariaIdOrderByNombreAsc(INMOBILIARIA);
    }

    @Test
    void sinParametrosGuardadosNoHayRestriccion() {
        when(parametros.findById(anyLong())).thenReturn(Optional.empty());
        assertThat(acceso.restringido(usuario(LAURA, Rol.ASESOR, INMOBILIARIA))).isFalse();
    }
}
