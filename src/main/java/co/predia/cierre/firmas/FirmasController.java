package co.predia.cierre.firmas;

import co.predia.comun.seguridad.SesionActual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/firmas-proximas")
@Tag(name = "Firmas próximas")
public class FirmasController {

    private final ServicioFirmasProximas servicio;
    private final SesionActual sesion;

    public FirmasController(ServicioFirmasProximas servicio, SesionActual sesion) {
        this.servicio = servicio;
        this.sesion = sesion;
    }

    @GetMapping
    @Operation(summary = "Negocios abiertos ordenados por fecha de firma, con los días que faltan y los documentos pendientes")
    public ServicioFirmasProximas.Respuesta firmas() {
        return servicio.firmas(sesion.usuario());
    }
}
