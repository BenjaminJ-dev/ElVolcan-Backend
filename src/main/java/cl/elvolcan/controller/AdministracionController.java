package cl.elvolcan.controller;

import cl.elvolcan.service.IndicadoresService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ProblemDetail;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.media.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/indicadores")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Indicadores", description = "Resumen de productos, usuarios, pedidos e inventario.")
public class AdministracionController {
    private final IndicadoresService servicio;

    public AdministracionController(IndicadoresService s) {
        servicio = s;
    }

    @GetMapping
    @Operation(summary = "Consultar indicadores", description = "Requiere ADMINISTRADOR. El monto entregado no representa pagos cobrados.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Indicadores actuales",
            content = @Content(mediaType = "application/json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object")))})
    public Map<String, Object> obtener() {
        return servicio.obtener();
    }
}
