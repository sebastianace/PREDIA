package co.predia.marca;

import co.predia.comun.seguridad.SesionActual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * La marca de la inmobiliaria. Leerla es de cualquier usuario (el personal, los propietarios y los compradores la ven en
 * sus pantallas); cambiarla es solo del ADMIN. La versión pública sirve para el ingreso, antes de iniciar sesión.
 */
@RestController
@RequestMapping("/api/marca")
@Tag(name = "Marca de la inmobiliaria")
public class MarcaController {

    private final ServicioMarca servicio;
    private final SesionActual sesion;

    public MarcaController(ServicioMarca servicio, SesionActual sesion) {
        this.servicio = servicio;
        this.sesion = sesion;
    }

    @GetMapping
    @Operation(summary = "La marca de la inmobiliaria del usuario")
    public ServicioMarca.Marca marca() {
        return servicio.obtener(sesion.inmobiliariaId());
    }

    @GetMapping("/publica")
    @Operation(summary = "La marca para el ingreso, sin sesión: la del dominio con que se entró o la de la única inmobiliaria instalada")
    public ServicioMarca.Marca publica(HttpServletRequest peticion) {
        return servicio.publica(peticion.getServerName());
    }

    @GetMapping("/paleta")
    @Operation(summary = "Calcula la paleta de un color principal, sin guardar nada (vista previa del ADMIN)")
    public PaletaMarca.Resultado paleta(@RequestParam String color) {
        return PaletaMarca.derivar(color);
    }

    @PutMapping
    @Operation(summary = "Guarda la marca (solo ADMIN)")
    public ServicioMarca.Marca guardar(@RequestBody ServicioMarca.SolicitudMarca solicitud) {
        return servicio.guardar(sesion.inmobiliariaId(), solicitud);
    }

    @PutMapping("/logo")
    @Operation(summary = "Sube el logo (PNG, JPG o GIF; mejor PNG con fondo transparente). Solo ADMIN")
    public ServicioMarca.Marca subirLogo(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        return servicio.guardarLogo(sesion.inmobiliariaId(), archivo.getBytes());
    }

    @DeleteMapping("/logo")
    @Operation(summary = "Quita el logo (solo ADMIN)")
    public ServicioMarca.Marca quitarLogo() {
        return servicio.quitarLogo(sesion.inmobiliariaId());
    }
}
