package co.predia.marca;

import co.predia.comun.web.ReglaNegocioException;
import co.predia.marca.ServicioMarca.SolicitudMarca;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValidacionMarcaTest {

    private static SolicitudMarca base() {
        return new SolicitudMarca("Helen Rodríguez", "Asesora Inmobiliaria", "#237FC0", TipoLetra.MODERNA, "311 877 7719",
                "@helenjohanna07", "helenrodriguez617", "Asesoria Inmobiliaria Helen Rodriguez", "helenjohanna07@gmail.com",
                null, List.of("Especialista en reducción de crédito hipotecario, Ley 546 de 1999",
                "Asesoría en compra con las fuerzas militares y de policía (Caja Honor)"), null);
    }

    private static SolicitudMarca con(java.util.function.UnaryOperator<SolicitudMarca> cambio) {
        return cambio.apply(base());
    }

    @Test
    void aceptaLaMarcaDeHelenRodriguezYLaNormaliza() {
        var s = ServicioMarca.normalizar(base());
        assertThat(s.colorPrincipal()).isEqualTo("#237fc0");
        assertThat(s.sitioWeb()).as("la página web no existe: queda vacía").isNull();
        assertThat(s.servicios()).hasSize(2);
        assertThat(s.dominio()).isNull();
    }

    @Test
    void elSitioWebEsOpcionalYSiVieneSeCompletaConHttps() {
        var s = ServicioMarca.normalizar(con(b -> new SolicitudMarca(b.nombreComercial(), null, b.colorPrincipal(), null,
                null, null, null, null, null, "  www.ejemplo.co ", null, null)));
        assertThat(s.sitioWeb()).isEqualTo("https://www.ejemplo.co");
        assertThat(s.tipoLetra()).isEqualTo(TipoLetra.MODERNA);
        assertThat(s.servicios()).isEmpty();
    }

    @Test
    void rechazaLoInvalido() {
        assertThatThrownBy(() -> ServicioMarca.normalizar(con(b -> new SolicitudMarca("  ", null, "#237fc0", null, null, null, null, null, null, null, null, null))))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("nombre");
        assertThatThrownBy(() -> ServicioMarca.normalizar(con(b -> new SolicitudMarca("X", null, "azul", null, null, null, null, null, null, null, null, null))))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("#RRGGBB");
        assertThatThrownBy(() -> ServicioMarca.normalizar(con(b -> new SolicitudMarca("X", null, "#237fc0", null, null, null, null, null, "no-es-correo", null, null, null))))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("correo");
        assertThatThrownBy(() -> ServicioMarca.normalizar(con(b -> new SolicitudMarca("X", null, "#237fc0", null, null, null, null, null, null, "http://", null, null))))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("sitio web");
        assertThatThrownBy(() -> ServicioMarca.normalizar(con(b -> new SolicitudMarca("X".repeat(101), null, "#237fc0", null, null, null, null, null, null, null, null, null))))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("demasiado largo");
    }

    @Test
    void permiteComoMaximoCuatroLineasDeServicios() {
        var cinco = List.of("a", "b", "c", "d", "e");
        assertThatThrownBy(() -> ServicioMarca.normalizar(con(b -> new SolicitudMarca("X", null, "#237fc0", null, null, null, null, null, null, null, cinco, null))))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("4 líneas");
        // Las líneas en blanco no cuentan.
        var conBlancos = List.of("a", " ", "b", "", "c", "d");
        assertThat(ServicioMarca.normalizar(con(b -> new SolicitudMarca("X", null, "#237fc0", null, null, null, null, null, null, null, conBlancos, null))).servicios())
                .containsExactly("a", "b", "c", "d");
    }

    @Test
    void laDireccionPropiaSoloLlevaLetrasNumerosPuntosYGuiones() {
        assertThat(ServicioMarca.normalizar(con(b -> new SolicitudMarca("X", null, "#237fc0", null, null, null, null, null, null, null, null, "Helen.Predia.CO"))).dominio())
                .isEqualTo("helen.predia.co");
        for (String malo : new String[]{"helen predia", "http://helen.co", "helen.co/ruta", "-helen.co", "helen_co.com"}) {
            assertThatThrownBy(() -> ServicioMarca.normalizar(con(b -> new SolicitudMarca("X", null, "#237fc0", null, null, null, null, null, null, null, null, malo))))
                    .as(malo).isInstanceOf(ReglaNegocioException.class);
        }
    }

    @Test
    void laFirmaDelCorreoSoloTrae_lo_que_haya() {
        var completa = new MarcaRepositorio.Fila(1L, "Helen Rodríguez", "Asesora Inmobiliaria", "#237fc0", TipoLetra.MODERNA,
                "311 877 7719", null, null, null, "helenjohanna07@gmail.com", null, "", null);
        assertThat(ServicioMarca.firma(completa)).isEqualTo("\n\n--\nHelen Rodríguez · Asesora Inmobiliaria\nWhatsApp 311 877 7719\nhelenjohanna07@gmail.com");
        var minima = new MarcaRepositorio.Fila(1L, "Helen", null, "#237fc0", TipoLetra.MODERNA, null, null, null, null, null, null, "", null);
        assertThat(ServicioMarca.firma(minima)).isEqualTo("\n\n--\nHelen");
    }
}
