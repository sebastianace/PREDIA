package co.predia.inventario.publicacion;

import co.predia.comun.web.ReglaNegocioException;
import co.predia.inventario.EstadoInmueble;
import co.predia.inventario.publicacion.ReglasAnuncios.Alerta;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReglasAnunciosTest {

    private static BigDecimal p(String v) {
        return new BigDecimal(v);
    }

    @Test
    void sinAnunciosNuncaHayAlerta() {
        assertThat(ReglasAnuncios.evaluar(EstadoInmueble.VENDIDO, p("300000000"), List.of())).isEmpty();
        assertThat(ReglasAnuncios.evaluar(EstadoInmueble.DISPONIBLE, p("300000000"), List.of())).isEmpty();
    }

    @Test
    void unInmuebleQueYaNoEstaDisponibleYSigueAnunciadoSeDebeRetirar() {
        for (EstadoInmueble e : List.of(EstadoInmueble.VENDIDO, EstadoInmueble.SEPARADO, EstadoInmueble.ARRENDADO)) {
            assertThat(ReglasAnuncios.evaluar(e, p("300000000"), List.of(p("300000000")))).contains(Alerta.RETIRAR);
        }
    }

    @Test
    void disponibleConElPrecioDelAnuncioDistintoEsPrecioViejo() {
        assertThat(ReglasAnuncios.evaluar(EstadoInmueble.DISPONIBLE, p("268000000"), List.of(p("275000000"))))
                .contains(Alerta.PRECIO_VIEJO);
    }

    @Test
    void disponibleConElPrecioAlDiaNoTieneAlerta() {
        assertThat(ReglasAnuncios.evaluar(EstadoInmueble.DISPONIBLE, p("300000000"), List.of(p("300000000.00"))))
                .as("la escala no cuenta: 300000000 y 300000000.00 son el mismo precio").isEmpty();
    }

    @Test
    void conUnSoloAnuncioViejoAlcanzaParaAvisar() {
        assertThat(ReglasAnuncios.evaluar(EstadoInmueble.DISPONIBLE, p("300000000"),
                List.of(p("300000000"), p("290000000")))).contains(Alerta.PRECIO_VIEJO);
    }

    @Test
    void siSeDanLasDosMandaRetirar() {
        assertThat(ReglasAnuncios.evaluar(EstadoInmueble.VENDIDO, p("300000000"), List.of(p("250000000"))))
                .contains(Alerta.RETIRAR);
    }

    @Test
    void elEnlaceDebeSerHttpOHttpsYEsOpcional() {
        assertThat(ServicioPublicaciones.enlaceValido(null)).isNull();
        assertThat(ServicioPublicaciones.enlaceValido("   ")).isNull();
        assertThat(ServicioPublicaciones.enlaceValido(" https://www.instagram.com/p/abc ")).isEqualTo("https://www.instagram.com/p/abc");
        assertThatThrownBy(() -> ServicioPublicaciones.enlaceValido("javascript:alert(1)")).isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> ServicioPublicaciones.enlaceValido("ftp://x.com/a")).isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> ServicioPublicaciones.enlaceValido("no es un enlace")).isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> ServicioPublicaciones.enlaceValido("https://x.com/" + "a".repeat(500))).isInstanceOf(ReglaNegocioException.class);
    }
}
