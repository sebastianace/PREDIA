package co.predia.comun.ia;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/sistema")
@Tag(name = "Sistema")
public class SistemaController {

    private final EstadoIa estadoIa;
    private final JdbcTemplate jdbc;

    public SistemaController(EstadoIa estadoIa, JdbcTemplate jdbc) {
        this.estadoIa = estadoIa;
        this.jdbc = jdbc;
    }

    /**
     * Para el monitoreo (UptimeRobot, el healthcheck de Docker): responde 200 si la aplicación y la base de datos están
     * vivas y 503 si no. Es público y no revela nada: ni versiones, ni nombres, ni datos.
     */
    @GetMapping("/salud")
    @Operation(summary = "Salud del servicio: 200 si la aplicación y la base de datos responden")
    public ResponseEntity<Map<String, String>> salud() {
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(Map.of("estado", "ok"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("estado", "sin-base-de-datos"));
        }
    }

    @GetMapping("/estado")
    @Operation(summary = "Indica si la IA está disponible, para mostrar el aviso de modo manual")
    public EstadoSistema estado() {
        String aviso = estadoIa.disponible() ? null
                : "La IA no está disponible: " + co.predia.comun.Producto.NOMBRE + " funciona en modo manual (formularios y búsqueda por texto).";
        return new EstadoSistema(estadoIa.disponible(), estadoIa.proveedor(), estadoIa.modeloChat(),
                estadoIa.modeloEmbeddings(), aviso);
    }

    public record EstadoSistema(boolean iaDisponible, String proveedor, String modeloChat, String modeloEmbeddings,
                         String aviso) {
    }
}
