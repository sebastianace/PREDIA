package co.predia.cierre.negocio;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La salvaguarda de «cada asesor ve solo sus negocios»: todo código que lee negocios a nombre de un usuario del personal
 * debe pasar por {@link AccesoNegocios}. Esta prueba lee el código fuente y falla si aparece una lectura directa del
 * repositorio en un archivo que no está en la lista de abajo. Si agregas código nuevo que lee negocios, usa
 * {@code AccesoNegocios}; solo si de verdad no corresponde, agrégalo aquí con su razón.
 */
class ReglaDeAccesoANegociosTest {

    private static final Pattern LECTURA_DIRECTA = Pattern.compile("\\bnegocios\\.find[A-Za-z]*\\(");

    /** Archivo → por qué puede leer negocios sin pasar por AccesoNegocios. */
    private static final Set<String> PERMITIDOS = Set.of(
            "AccesoNegocios.java",          // es la regla misma
            "GeneradorDiario.java",         // trabajo del sistema, no atiende a ningún usuario
            "RecordatorioController.java",  // solo pone el nombre a un recordatorio que el usuario ya puede ver
            "ServicioRecordatorios.java",   // idem: las acciones verifican con AccesoNegocios antes
            "ResumenDiarioService.java",    // ya filtra por el asesor de cada negocio
            "ServicioFirmasProximas.java",  // idem
            "ServicioAccesoPortal.java",    // solo cuenta las ventas de un vendedor para redactar el correo de invitación
            "ServicioPortal.java");         // el propietario ve SUS ventas (otro rol, otra puerta)

    private static Set<String> archivosQueLeenNegocios() throws IOException {
        Set<String> encontrados = new TreeSet<>();
        try (Stream<Path> archivos = Files.walk(Path.of("src/main/java"))) {
            for (Path p : (Iterable<Path>) archivos.filter(f -> f.toString().endsWith(".java"))::iterator) {
                if (LECTURA_DIRECTA.matcher(Files.readString(p)).find()) {
                    encontrados.add(p.getFileName().toString());
                }
            }
        }
        return encontrados;
    }

    @Test
    void ningunArchivoNuevoLeeNegociosPorFueraDeAccesoNegocios() throws IOException {
        assertThat(archivosQueLeenNegocios())
                .as("Estos archivos leen negocios directamente del repositorio. Usa AccesoNegocios (o, si de verdad no "
                        + "corresponde, agrégalos a PERMITIDOS con su razón).")
                .isSubsetOf(PERMITIDOS);
    }

    @Test
    void laListaDePermitidosNoTieneArchivosQueYaNoLeenNegocios() throws IOException {
        assertThat(PERMITIDOS).as("Quita de PERMITIDOS lo que ya no lee negocios directamente.")
                .isSubsetOf(archivosQueLeenNegocios());
    }
}
