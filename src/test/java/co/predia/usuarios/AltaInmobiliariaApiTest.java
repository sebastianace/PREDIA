package co.predia.usuarios;

import co.predia.comun.web.ReglaNegocioException;
import co.predia.inmobiliaria.Rol;
import co.predia.soporte.PruebaIntegracion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AltaInmobiliariaApiTest extends PruebaIntegracion {

    @Autowired ServicioAltaInmobiliaria altas;

    private static String sufijo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void creaLaInmobiliariaConSusParametrosYUnAdministradorSinContrasena() {
        String s = sufijo();
        var r = altas.crear("Inmobiliaria Nueva " + s, "NIT-" + s, "Floridablanca", "Ana Gómez", "ana-" + s + "@ejemplo.test");

        assertThat(r.enlaceActivacion()).contains("activar");
        var admin = usuarios.findByEmailIgnoreCaseAndActivoTrue("ana-" + s + "@ejemplo.test").orElseThrow();
        assertThat(admin.getRol()).isEqualTo(Rol.ADMIN);
        assertThat(admin.getInmobiliariaId()).isEqualTo(r.inmobiliariaId());
        assertThat(parametros.findById(r.inmobiliariaId())).isPresent();
        assertThat(inmobiliarias.findById(r.inmobiliariaId()).orElseThrow().getCiudad()).isEqualTo("Floridablanca");
    }

    @Test
    void noPermiteRepetirElNitNiElCorreo() {
        String s = sufijo();
        altas.crear("Inmobiliaria Uno " + s, "NIT-" + s, null, "Ana", "uno-" + s + "@ejemplo.test");

        assertThatThrownBy(() -> altas.crear("Otra " + s, "NIT-" + s, null, "Beto", "dos-" + s + "@ejemplo.test"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("NIT");
        assertThatThrownBy(() -> altas.crear("Otra " + s, "NIT2-" + s, null, "Beto", "UNO-" + s + "@ejemplo.test"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("correo");
    }

    @Test
    void dosInmobiliariasNuevasQuedanSeparadas() {
        String s = sufijo();
        var a = altas.crear("Inmobiliaria A " + s, "A-" + s, null, "Ana", "a-" + s + "@ejemplo.test");
        var b = altas.crear("Inmobiliaria B " + s, "B-" + s, null, "Beto", "b-" + s + "@ejemplo.test");

        assertThat(a.inmobiliariaId()).isNotEqualTo(b.inmobiliariaId());
        assertThat(usuarios.findByEmailIgnoreCaseAndActivoTrue("a-" + s + "@ejemplo.test").orElseThrow().getInmobiliariaId())
                .isEqualTo(a.inmobiliariaId());
    }
}
