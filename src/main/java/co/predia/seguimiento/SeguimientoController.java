package co.predia.seguimiento;

import co.predia.comun.seguridad.SesionActual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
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

import java.time.LocalDate;
import java.util.List;

/** Seguimiento de clientes: a quién escribir hoy, el borrador del mensaje y el historial de contactos. */
@RestController
@RequestMapping("/api")
@Tag(name = "Seguimiento de clientes")
public class SeguimientoController {

    private final ServicioSeguimiento servicio;
    private final SesionActual sesion;

    public SeguimientoController(ServicioSeguimiento servicio, SesionActual sesion) {
        this.servicio = servicio;
        this.sesion = sesion;
    }

    @GetMapping("/seguimiento/hoy")
    @Operation(summary = "Los clientes a quienes hay que escribirles hoy, los más urgentes primero")
    public ServicioSeguimiento.Bandeja hoy() {
        return servicio.bandeja(sesion.inmobiliariaId());
    }

    @PostMapping("/seguimiento/clientes/{id}/borrador")
    @Operation(summary = "Prepara el mensaje de WhatsApp con inmuebles que encajan. Es una sugerencia: no envía ni guarda nada")
    public ServicioSeguimiento.BorradorDto borrador(@PathVariable Long id) {
        return servicio.borrador(sesion.usuario(), id);
    }

    @PostMapping("/seguimiento/clientes/{id}/posponer")
    @Operation(summary = "Saca al cliente de la bandeja y lo vuelve a mostrar dentro de unos días")
    public ServicioSeguimiento.Seguimiento posponer(@PathVariable Long id, @Valid @RequestBody Posponer p) {
        return servicio.posponer(sesion.inmobiliariaId(), id, p.dias());
    }

    @GetMapping("/clientes/{id}/seguimiento")
    @Operation(summary = "Estado, origen e historial de contactos de un cliente")
    public ServicioSeguimiento.Seguimiento detalle(@PathVariable Long id) {
        return servicio.detalle(sesion.inmobiliariaId(), id);
    }

    @PutMapping("/clientes/{id}/seguimiento")
    @Operation(summary = "Cambia el estado, el origen o el próximo contacto de un cliente")
    public ServicioSeguimiento.Seguimiento actualizar(@PathVariable Long id, @Valid @RequestBody ActualizarSeguimiento s) {
        return servicio.actualizar(sesion.inmobiliariaId(), id, new ServicioSeguimiento.SolicitudSeguimiento(
                s.estado(), s.fuente(), s.motivoDescarte(), s.proximoContacto()));
    }

    @PostMapping("/clientes/{id}/contactos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra que se habló o se escribió con el cliente (y qué inmuebles se le ofrecieron)")
    public ServicioSeguimiento.Seguimiento registrarContacto(@PathVariable Long id, @Valid @RequestBody NuevoContacto c) {
        return servicio.registrarContacto(sesion.usuario(), id, new ServicioSeguimiento.SolicitudContacto(c.canal(),
                c.nota(), c.inmueblesOfrecidos(), c.proximoContacto(), c.estado(), c.motivoDescarte()));
    }

    public record Posponer(@Min(1) @Max(30) int dias) {
    }

    public record ActualizarSeguimiento(co.predia.clientes.EstadoSeguimiento estado,
                                        co.predia.clientes.FuenteCliente fuente,
                                        @Size(max = 200) String motivoDescarte, LocalDate proximoContacto) {
    }

    public record NuevoContacto(@NotNull CanalContacto canal, @Size(max = 1000) String nota,
                                @Size(max = 10) List<Long> inmueblesOfrecidos, LocalDate proximoContacto,
                                co.predia.clientes.EstadoSeguimiento estado, @Size(max = 200) String motivoDescarte) {
    }
}
