package co.predia.seguimiento;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EnlaceWhatsappTest {

    @Test
    void aceptaCelularesColombianosConOSinIndicativoYFormato() {
        assertThat(EnlaceWhatsapp.normalizar("3101234567")).isEqualTo("573101234567");
        assertThat(EnlaceWhatsapp.normalizar("310 123 4567")).isEqualTo("573101234567");
        assertThat(EnlaceWhatsapp.normalizar("+57 310-123-4567")).isEqualTo("573101234567");
        assertThat(EnlaceWhatsapp.normalizar("573101234567")).isEqualTo("573101234567");
    }

    @Test
    void rechazaLoQueNoEsUnCelularColombiano() {
        assertThat(EnlaceWhatsapp.normalizar(null)).isNull();
        assertThat(EnlaceWhatsapp.normalizar("")).isNull();
        assertThat(EnlaceWhatsapp.normalizar("6076331234")).as("fijo de Bucaramanga").isNull();
        assertThat(EnlaceWhatsapp.normalizar("12345")).isNull();
        assertThat(EnlaceWhatsapp.normalizar("+1 415 555 2671")).isNull();
    }

    @Test
    void elTextoVaCodificadoYSinSignosMasParaLosEspacios() {
        String enlace = EnlaceWhatsapp.construir("3101234567", "Hola Lucía, ¿cómo estás? $265.000.000 & más");
        assertThat(enlace).startsWith("https://wa.me/573101234567?text=");
        assertThat(enlace).doesNotContain(" ").doesNotContain("+").doesNotContain("&").doesNotContain("¿");
        assertThat(enlace).contains("Hola%20Luc%C3%ADa");
    }

    @Test
    void sinCelularValidoNoHayEnlace() {
        assertThat(EnlaceWhatsapp.construir("6076331234", "Hola")).isNull();
    }
}
