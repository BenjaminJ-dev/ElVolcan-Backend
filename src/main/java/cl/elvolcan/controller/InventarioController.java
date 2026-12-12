package cl.elvolcan.controller;

import cl.elvolcan.service.InventarioService;
import cl.elvolcan.dto.Contratos.StockVista;
import cl.elvolcan.dto.Contratos.MovimientoVista;
import cl.elvolcan.dto.Contratos.ReponerStock;
import cl.elvolcan.dto.Contratos.AjustarStock;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ProblemDetail;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.media.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventario")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Inventario", description = "Stock físico, comprometido y disponible; ajustes manuales transaccionales.")
public class InventarioController {
    private final InventarioService servicio;

    public InventarioController(InventarioService s) {
        servicio = s;
    }

    @GetMapping
    @Operation(summary = "Listar inventario", description = "Incluye productos inactivos. Requiere OPERADOR o ADMINISTRADOR.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Inventario de todos los productos",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = StockVista.class)))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object")))})
    public List<StockVista> listar() {
        return servicio.listar();
    }

    @GetMapping("/movimientos")
    @Operation(summary = "Consultar movimientos manuales recientes",
            description = "Devuelve las últimas 20 reposiciones y ajustes, con motivo y stock anterior y nuevo. Requiere OPERADOR o ADMINISTRADOR.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Movimientos recientes",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = MovimientoVista.class)))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object")))})
    public List<MovimientoVista> movimientos() {
        return servicio.movimientosRecientes();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar inventario de un producto", description = "Requiere OPERADOR o ADMINISTRADOR.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Stock del producto",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = StockVista.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Inventario inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public StockVista obtener(@Parameter(description = "Identificador del producto", example = "5KG") @PathVariable String id) {
        return servicio.obtener(id);
    }

    @PostMapping("/{id}/reposiciones")
    @Operation(summary = "Reponer stock físico", description = "Suma una cantidad positiva sin cambiar reservas. Requiere OPERADOR o ADMINISTRADOR.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ReponerStock.class), examples = @ExampleObject(value = "{\"cantidad\":5}")))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Stock actualizado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = StockVista.class))),
            @ApiResponse(responseCode = "400", description = "Cantidad inválida o fuera de rango",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Producto o inventario inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public StockVista reponer(@Parameter(description = "Identificador del producto", example = "5KG") @PathVariable String id,
                              @Valid @RequestBody ReponerStock datos) {
        return servicio.reponer(id, datos);
    }

    @PutMapping("/{id}/stock-fisico")
    @Operation(summary = "Ajustar stock físico", description = "Fija el stock corregido con motivo y no permite bajar del comprometido. Requiere OPERADOR o ADMINISTRADOR.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = AjustarStock.class), examples = @ExampleObject(
                    value = "{\"stockFisico\":25,\"motivo\":\"Conteo de bodega\"}")))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Stock ajustado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = StockVista.class))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Producto o inventario inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Stock inferior al comprometido",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public StockVista ajustar(@Parameter(description = "Identificador del producto", example = "5KG") @PathVariable String id,
                              @Valid @RequestBody AjustarStock datos) {
        return servicio.ajustar(id, datos);
    }
}
