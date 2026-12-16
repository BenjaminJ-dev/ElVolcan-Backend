package cl.elvolcan.controller;

import cl.elvolcan.service.PedidosService;
import cl.elvolcan.dto.Contratos.*;
import cl.elvolcan.entity.EstadoPedido;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.media.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Pedidos", description = "Creación, historial, gestión de estado y cancelación lógica.")
public class PedidosController {
    private final PedidosService servicio;

    public PedidosController(PedidosService s) {
        servicio = s;
    }

    @PostMapping("/pedidos")
    @Operation(summary = "Crear pedido", description = "Solo CLIENTE. Reserva stock disponible; máximo cuatro cilindros en total. Comprueba el precio esperado.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CrearPedido.class), examples = @ExampleObject(
                    value = "{\"nombre\":\"Cliente Ejemplo\",\"telefono\":\"912345678\",\"direccion\":\"Calle 123\",\"items\":[{\"productoId\":\"5KG\",\"cantidad\":2,\"precioEsperado\":6000}]}")))
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Pedido creado y reserva registrada",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PedidoVista.class))),
            @ApiResponse(responseCode = "400", description = "Datos, cantidades o productos duplicados inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Producto inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Precio, stock o estado del producto cambió",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<PedidoVista> crear(@Valid @RequestBody CrearPedido d) {
        var p = servicio.crear(d);
        return ResponseEntity.created(URI.create("/api/v1/pedidos/" + p.id())).body(p);
    }

    @GetMapping("/pedidos")
    @Operation(summary = "Listar pedidos para gestión", description = "OPERADOR y ADMINISTRADOR pueden filtrar por estado, ID y nombre de acceso del cliente.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Pedidos filtrados",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = PedidoVista.class)))),
            @ApiResponse(responseCode = "400", description = "Filtro inválido",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object")))})
    public List<PedidoVista> todos(@Parameter(description = "Estado técnico", example = "PENDIENTE") @RequestParam(required = false) EstadoPedido estado,
                                   @Parameter(description = "ID exacto del pedido", example = "12") @RequestParam(required = false) Long id,
                                   @Parameter(description = "Nombre de acceso exacto del cliente", example = "cliente1") @RequestParam(required = false) String cliente) {
        return servicio.listar(false, estado, id, cliente);
    }

    @GetMapping("/mis-pedidos")
    @Operation(summary = "Listar mis pedidos", description = "Solo CLIENTE. El servidor limita la consulta a la cuenta autenticada.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Historial propio",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = PedidoVista.class)))),
            @ApiResponse(responseCode = "400", description = "Filtro inválido",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object")))})
    public List<PedidoVista> propios(@Parameter(description = "Estado técnico", example = "PENDIENTE") @RequestParam(required = false) EstadoPedido estado,
                                     @Parameter(description = "ID exacto del pedido", example = "12") @RequestParam(required = false) Long id) {
        return servicio.listar(true, estado, id, null);
    }

    @GetMapping("/pedidos/{id}")
    @Operation(summary = "Consultar detalle de pedido", description = "CLIENTE ve solo pedidos propios; OPERADOR y ADMINISTRADOR pueden consultar todos.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Pedido y sus ítems históricos",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PedidoVista.class))),
            @ApiResponse(responseCode = "400", description = "ID inválido",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Pedido ajeno o rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Pedido inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public PedidoVista obtener(@Parameter(description = "ID del pedido", example = "12") @PathVariable Long id) {
        return servicio.obtener(id);
    }

    @PatchMapping("/pedidos/{id}/estado")
    @Operation(summary = "Avanzar estado de pedido", description = "OPERADOR o ADMINISTRADOR. Solo PENDIENTE → EN_CAMINO → ENTREGADO; entregar descuenta stock físico una vez.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CambiarEstado.class), examples = @ExampleObject(value = "{\"estado\":\"EN_CAMINO\"}")))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Estado actualizado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PedidoVista.class))),
            @ApiResponse(responseCode = "400", description = "Estado o ID inválido",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Pedido inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Transición inválida o stock físico inconsistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public PedidoVista avanzar(@Parameter(description = "ID del pedido", example = "12") @PathVariable Long id,
                               @Valid @RequestBody CambiarEstado d) {
        return servicio.avanzar(id, d.estado());
    }

    @PatchMapping("/pedidos/{id}/cancelacion")
    @Operation(summary = "Cancelar pedido", description = "CLIENTE propietario, OPERADOR o ADMINISTRADOR. Solo PENDIENTE; conserva el historial y libera la reserva.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Pedido cancelado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PedidoVista.class))),
            @ApiResponse(responseCode = "400", description = "ID inválido",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Pedido ajeno o rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Pedido inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Pedido no pendiente o ya cancelado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public PedidoVista cancelar(@Parameter(description = "ID del pedido", example = "12") @PathVariable Long id) {
        return servicio.cancelar(id, null);
    }

    @PatchMapping("/pedidos/{id}/detalles/{detalleId}/cancelacion")
    @Operation(summary = "Cancelar ítem de pedido", description = "CLIENTE propietario, OPERADOR o ADMINISTRADOR. Solo PENDIENTE; libera la reserva del ítem sin borrar su historial.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Ítem cancelado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PedidoVista.class))),
            @ApiResponse(responseCode = "400", description = "ID inválido",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Pedido ajeno o rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Pedido o ítem inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Pedido no pendiente o ítem ya cancelado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public PedidoVista cancelarItem(@Parameter(description = "ID del pedido", example = "12") @PathVariable Long id,
                                    @Parameter(description = "ID del ítem", example = "31") @PathVariable Long detalleId) {
        return servicio.cancelar(id, detalleId);
    }
}
