package co.predia.inventario.publicacion;

import co.predia.comun.seguridad.SesionActual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/** Dueño y anuncios del inmueble. Solo el personal: el comprador nunca ve el dueño. */
@RestController
@RequestMapping("/api")
@Tag(name = "Anuncios del inmueble")
public class PublicacionController {

    private final ServicioPublicaciones servicio;
    private final SesionActual sesion;

    public PublicacionController(ServicioPublicaciones servicio, SesionActual sesion) {
        this.servicio = servicio;
        this.sesion = sesion;
    }

    @GetMapping("/inventario/extras")
    @Operation(summary = "Dueño, anuncios y alertas de cada inmueble, y cuántos anuncios hay que retirar o corregir")
    public ServicioPublicaciones.ExtrasInventario extras() {
        return servicio.extras(sesion.inmobiliariaId());
    }

    @GetMapping("/inmuebles/{id}/publicaciones")
    @Operation(summary = "Los anuncios activos de un inmueble")
    public List<ServicioPublicaciones.PublicacionDto> publicaciones(@PathVariable Long id) {
        return servicio.publicaciones(sesion.inmobiliariaId(), id);
    }

    @PutMapping("/inmuebles/{id}/publicaciones/{canal}")
    @Operation(summary = "Activa el anuncio de un canal o actualiza su enlace y su precio. Predia no publica nada: solo lo registra")
    public ServicioPublicaciones.PublicacionDto guardar(@PathVariable Long id, @PathVariable CanalPublicacion canal,
                                                         @Valid @RequestBody SolicitudPublicacion s) {
        return servicio.guardar(sesion.inmobiliariaId(), id, canal, s.enlace(), s.precioPublicado());
    }

    @PostMapping("/inmuebles/{id}/publicaciones/{canal}/precio-al-dia")
    @Operation(summary = "«Ya lo corregí»: el anuncio queda con el precio actual del inmueble")
    public ServicioPublicaciones.PublicacionDto precioAlDia(@PathVariable Long id, @PathVariable CanalPublicacion canal) {
        return servicio.ponerPrecioAlDia(sesion.inmobiliariaId(), id, canal);
    }

    @PostMapping("/inmuebles/{id}/publicaciones/{canal}/retirar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "«Ya lo retiré»: el anuncio deja de contar como publicado")
    public void retirar(@PathVariable Long id, @PathVariable CanalPublicacion canal) {
        servicio.retirar(sesion.inmobiliariaId(), id, canal);
    }

    @PutMapping("/inmuebles/{id}/propietario")
    @Operation(summary = "Asigna el dueño del inmueble (o lo quita con propietarioId nulo)")
    public ServicioPublicaciones.DuenoDto asignarDueno(@PathVariable Long id, @Valid @RequestBody SolicitudDueno s) {
        return servicio.asignarDueno(sesion.inmobiliariaId(), id, s.propietarioId());
    }

    public record SolicitudPublicacion(@Size(max = 500) String enlace, @DecimalMin("0.01") BigDecimal precioPublicado) {
    }

    public record SolicitudDueno(Long propietarioId) {
    }
}
