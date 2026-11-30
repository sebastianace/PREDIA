package co.predia.clientes;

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
 * La salvaguarda de «cada asesor ve sus clientes»: todo código que lee clientes a nombre de un usuario debe pasar por
 * {@link AccesoClientes}. Esta prueba lee el código fuente y falla si aparece una lectura directa del repositorio en un
 * archivo que no está en la lista de abajo. Si agregas código nuevo que lee clientes, usa {@code AccesoClientes}; solo
 * si de verdad no corresponde (por ejemplo, el cliente propio del comprador), agrégalo aquí con su razón.
 */
class ReglaDeAccesoAClientesTest {

    private static final Pattern LECTURA_DIRECTA = Pattern.compile(
            "\\bclientes\\.(findByIdAndInmobiliariaId|findByInmobiliariaIdOrderByNombreAsc|"
                    + "findByInmobiliariaIdAndAsesorIdOrderByNombreAsc|findAll|findById)\\(");

    /** Archivo → por qué puede leer clientes sin pasar por AccesoClientes. */
    private static final Set<String> PERMITIDOS = Set.of(
            "AccesoClientes.java",            // es la regla misma
            "PresupuestoService.java",        // calcula para un cliente que quien lo llama ya verificó con AccesoClientes
            "SimuladorCreditoService.java",   // idem: los controladores del personal verifican antes; el asistente resuelve con AccesoClientes
            "SimuladorReduccionService.java", // idem
            "ServicioComprador.java",         // el comprador lee SU propio cliente (su usuario lo trae enlazado)
            "ServicioSolicitudes.java",       // solo pone el nombre a solicitudes que el usuario ya puede ver
            "NegocioController.java",         // solo pone el nombre del comprador a un negocio que el usuario ya puede ver
            "DatosDemo.java");                // siembra de la demo, no atiende a ningún usuario

    @Test
    void ningunArchivoNuevoLeeClientesPorFueraDeAccesoClientes() throws IOException {
        Set<String> encontrados = new TreeSet<>();
        try (Stream<Path> archivos = Files.walk(Path.of("src/main/java"))) {
            for (Path p : (Iterable<Path>) archivos.filter(f -> f.toString().endsWith(".java"))::iterator) {
                if (LECTURA_DIRECTA.matcher(Files.readString(p)).find()) {
                    encontrados.add(p.getFileName().toString());
                }
            }
        }
        assertThat(encontrados)
                .as("Estos archivos leen clientes directamente del repositorio. Usa AccesoClientes (o, si de verdad no "
                        + "corresponde, agrégalos a PERMITIDOS con su razón).")
                .isSubsetOf(PERMITIDOS);
    }

    @Test
    void laListaDePermitidosNoTieneArchivosQueYaNoLeenClientes() throws IOException {
        Set<String> encontrados = new TreeSet<>();
        try (Stream<Path> archivos = Files.walk(Path.of("src/main/java"))) {
            for (Path p : (Iterable<Path>) archivos.filter(f -> f.toString().endsWith(".java"))::iterator) {
                if (LECTURA_DIRECTA.matcher(Files.readString(p)).find()) {
                    encontrados.add(p.getFileName().toString());
                }
            }
        }
        // Una excepción que ya no hace falta se quita: la lista no debe crecer en silencio.
        assertThat(PERMITIDOS).isSubsetOf(encontrados);
    }
}
