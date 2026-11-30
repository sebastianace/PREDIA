package co.predia.marca;

import co.predia.comun.seguridad.SesionActual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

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

    @PutMapping("/icono")
    @Operation(summary = "Sube el ícono de la pestaña y de la pantalla de inicio (PNG, JPG o GIF, cuadrado). Solo ADMIN")
    public ServicioMarca.Marca subirIcono(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        return servicio.guardarIcono(sesion.inmobiliariaId(), archivo.getBytes());
    }

    @DeleteMapping("/icono")
    @Operation(summary = "Quita el ícono (solo ADMIN)")
    public ServicioMarca.Marca quitarIcono() {
        return servicio.quitarIcono(sesion.inmobiliariaId());
    }

    @GetMapping("/icono/{lado}")
    @Operation(summary = "El ícono (192 o 512 píxeles) de la inmobiliaria del dominio, sin sesión")
    public ResponseEntity<byte[]> icono(@PathVariable int lado, HttpServletRequest peticion) {
        if (lado != ProcesadorIcono.LADOS[0] && lado != ProcesadorIcono.LADOS[1]) {
            return ResponseEntity.notFound().build();
        }
        return servicio.iconoPublico(peticion.getServerName(), lado)
                .map(png -> ResponseEntity.ok().contentType(MediaType.IMAGE_PNG)
                        .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
                        .header("X-Content-Type-Options", "nosniff").body(png))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping(value = "/manifest.webmanifest", produces = "application/manifest+json")
    @Operation(summary = "El manifiesto para agregar Predia (con la marca de la inmobiliaria) a la pantalla de inicio")
    public ResponseEntity<Map<String, Object>> manifiesto(HttpServletRequest peticion) {
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES).cachePublic())
                .body(servicio.manifiesto(peticion.getServerName()));
    }
}
