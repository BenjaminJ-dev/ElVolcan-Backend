package cl.elvolcan.controller;

import cl.elvolcan.service.ProductosService;
import cl.elvolcan.dto.Contratos.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.media.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Productos", description = "Catálogo público y administración de cilindros.")
public class ProductosController {
    private final ProductosService servicio;

    public ProductosController(ProductosService s) {
        servicio = s;
    }

    @GetMapping("/productos")
    @Operation(summary = "Listar catálogo público", description = "Solo muestra productos activos. No requiere sesión.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Productos activos",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = ProductoVista.class))))})
    public List<ProductoVista> productos() {
        return servicio.listar(false);
    }

    @GetMapping("/productos/{id}")
    @Operation(summary = "Consultar producto público", description = "Devuelve un producto activo; no requiere sesión.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Producto encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProductoVista.class))),
            @ApiResponse(responseCode = "404", description = "Producto inexistente o inactivo",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public ProductoVista producto(@Parameter(description = "Identificador del producto", example = "5KG") @PathVariable String id) {
        return servicio.obtener(id);
    }

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/admin/productos")
    @Operation(summary = "Listar todos los productos", description = "Incluye inactivos. Requiere ADMINISTRADOR.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Catálogo completo",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = ProductoVista.class)))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object")))})
    public List<ProductoVista> todos() {
        return servicio.listar(true);
    }

    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/admin/productos")
    @Operation(summary = "Crear producto", description = "Crea el producto y su inventario inicial. Requiere ADMINISTRADOR.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CrearProducto.class), examples = @ExampleObject(
                    value = "{\"id\":\"22KG\",\"nombre\":\"Cilindro GLP 22KG\",\"descripcion\":\"Uso residencial\",\"precio\":22000,\"stock\":10}")))
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Producto creado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProductoVista.class))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "409", description = "Identificador duplicado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<ProductoVista> crear(@Valid @RequestBody CrearProducto d) {
        var p = servicio.crear(d);
        return ResponseEntity.created(URI.create("/api/v1/productos/" + p.id())).body(p);
    }

    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/admin/productos/{id}")
    @Operation(summary = "Editar producto", description = "Actualiza nombre, descripción y precio vigente. Conserva precios históricos. Requiere ADMINISTRADOR.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = EditarProducto.class), examples = @ExampleObject(
                    value = "{\"nombre\":\"Cilindro GLP 22KG\",\"descripcion\":\"Uso residencial\",\"precio\":22500}")))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Producto actualizado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProductoVista.class))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Producto inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public ProductoVista editar(@Parameter(description = "Identificador del producto", example = "22KG") @PathVariable String id,
                                @Valid @RequestBody EditarProducto d) {
        return servicio.editar(id, d);
    }

    @Operation(summary = "Desactivar producto", description = "Deja de ofrecerlo para nuevas compras sin borrar historial ni inventario. Requiere ADMINISTRADOR.")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/admin/productos/{id}")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Producto desactivado"),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Producto inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<Void> eliminar(@Parameter(description = "Identificador del producto", example = "22KG") @PathVariable String id) {
        servicio.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}
