package co.predia.inventario.importacion;

import co.predia.comun.seguridad.SesionActual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Importación del inventario desde Excel (guardado como CSV): vista previa primero y, al confirmar, todo o nada. */
@RestController
@RequestMapping("/api/inmuebles/importar")
@Tag(name = "Importación de inventario")
public class ImportacionInmueblesController {

    private final ServicioImportacionInmuebles servicio;
    private final SesionActual sesion;

    public ImportacionInmueblesController(ServicioImportacionInmuebles servicio, SesionActual sesion) {
        this.servicio = servicio;
        this.sesion = sesion;
    }

    @GetMapping("/plantilla")
    @Operation(summary = "Descarga la plantilla CSV con las columnas y dos filas de ejemplo")
    public ResponseEntity<byte[]> plantilla() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"plantilla-inventario.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(ServicioImportacionInmuebles.plantilla().getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping
    @Operation(summary = "Revisa (confirmar=false, no guarda nada) o importa (confirmar=true) los inmuebles de un CSV. Todo o nada")
    public ServicioImportacionInmuebles.Reporte importar(@RequestParam("archivo") MultipartFile archivo,
                                                          @RequestParam(defaultValue = "false") boolean confirmar)
            throws IOException {
        return servicio.procesar(sesion.inmobiliariaId(), archivo.getBytes(), confirmar);
    }
}
