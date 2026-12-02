package co.predia.usuarios;

import co.predia.comun.web.ReglaNegocioException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValidacionAltaInmobiliariaTest {

    @Test
    void aceptaDatosValidosYNormalizaElCorreo() {
        assertThat(ServicioAltaInmobiliaria.validar("Inmobiliaria Cañaveral", "900123456", "Ana Gómez", "  Ana@Cañaveral.CO "))
                .isEqualTo(ServicioUsuarios.normalizar("  Ana@Cañaveral.CO "));
    }

    @Test
    void elNitEsOpcional() {
        assertThat(ServicioAltaInmobiliaria.validar("Inmobiliaria X", null, "Ana", "ana@x.co")).isEqualTo("ana@x.co");
        assertThat(ServicioAltaInmobiliaria.validar("Inmobiliaria X", "  ", "Ana", "ana@x.co")).isEqualTo("ana@x.co");
    }

    @Test
    void rechazaLoQueFalta() {
        assertThatThrownBy(() -> ServicioAltaInmobiliaria.validar(null, "1", "Ana", "ana@x.co"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("nombre de la inmobiliaria");
        assertThatThrownBy(() -> ServicioAltaInmobiliaria.validar("  ", "1", "Ana", "ana@x.co"))
                .isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> ServicioAltaInmobiliaria.validar("X", "1", " ", "ana@x.co"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("administrador");
    }

    @Test
    void rechazaCorreosInvalidos() {
        for (String malo : new String[]{null, "", "sin-arroba", "a@b", "a b@c.co", "@c.co"}) {
            assertThatThrownBy(() -> ServicioAltaInmobiliaria.validar("X", "1", "Ana", malo))
                    .as("correo «%s»", malo).isInstanceOf(ReglaNegocioException.class).hasMessageContaining("correo");
        }
    }

    @Test
    void rechazaNitYNombreDemasiadoLargos() {
        assertThatThrownBy(() -> ServicioAltaInmobiliaria.validar("X", "1".repeat(21), "Ana", "ana@x.co"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("NIT");
        assertThatThrownBy(() -> ServicioAltaInmobiliaria.validar("X".repeat(151), "1", "Ana", "ana@x.co"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("nombre");
    }
}
