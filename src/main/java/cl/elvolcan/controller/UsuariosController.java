package cl.elvolcan.controller;

import cl.elvolcan.service.UsuariosService;
import cl.elvolcan.dto.Contratos.*;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Usuarios", description = "Registro público, perfil propio y administración de cuentas.")
public class UsuariosController {
    private final UsuariosService servicio;

    public UsuariosController(UsuariosService s) {
        servicio = s;
    }

    @PostMapping("/auth/registro")
    @Operation(summary = "Registrar cliente", description = "Crea una cuenta CLIENTE activa. No requiere sesión.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Registro.class), examples = @ExampleObject(
                    value = "{\"usuario\":\"cliente1\",\"nombre\":\"Cliente Ejemplo\",\"password\":\"clave-de-ejemplo\"}")))
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Cliente registrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UsuarioVista.class))),
            @ApiResponse(responseCode = "400", description = "Datos o contraseña inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Usuario duplicado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<UsuarioVista> registrar(@Valid @RequestBody Registro d) {
        return ResponseEntity.status(201).body(servicio.registrar(d));
    }

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/auth/me")
    @Operation(summary = "Consultar perfil actual", description = "Devuelve la cuenta activa identificada por el JWT.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Perfil actual",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UsuarioVista.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content)})
    public UsuarioVista actual() {
        return servicio.actual();
    }

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/admin/usuarios")
    @Operation(summary = "Listar usuarios", description = "Incluye cuentas activas e inactivas. Requiere ADMINISTRADOR.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Usuarios registrados",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = UsuarioVista.class)))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object")))})
    public List<UsuarioVista> todos() {
        return servicio.listar();
    }

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/admin/usuarios/{id}")
    @Operation(summary = "Consultar usuario", description = "Devuelve una cuenta por ID. Requiere ADMINISTRADOR.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Usuario encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UsuarioVista.class))),
            @ApiResponse(responseCode = "400", description = "ID inválido",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Usuario inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public UsuarioVista obtener(@Parameter(description = "ID del usuario", example = "7") @PathVariable Long id) {
        return servicio.obtener(id);
    }

    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/admin/usuarios")
    @Operation(summary = "Crear cuenta interna", description = "Permite elegir CLIENTE, OPERADOR o ADMINISTRADOR. Requiere ADMINISTRADOR.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CrearUsuario.class), examples = @ExampleObject(
                    value = "{\"usuario\":\"operador1\",\"nombre\":\"Operador Ejemplo\",\"password\":\"clave-de-ejemplo\",\"rol\":\"OPERADOR\"}")))
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Cuenta creada",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UsuarioVista.class))),
            @ApiResponse(responseCode = "400", description = "Datos o contraseña inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "409", description = "Usuario duplicado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<UsuarioVista> crear(@Valid @RequestBody CrearUsuario datos) {
        return ResponseEntity.status(201).body(servicio.crear(datos));
    }

    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/admin/usuarios/{id}")
    @Operation(summary = "Editar nombre de usuario", description = "Conserva nombre de acceso, contraseña y pedidos históricos. Requiere ADMINISTRADOR.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = EditarUsuario.class), examples = @ExampleObject(value = "{\"nombre\":\"Nombre actualizado\"}")))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Usuario actualizado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UsuarioVista.class))),
            @ApiResponse(responseCode = "400", description = "Datos o ID inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Usuario inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public UsuarioVista editar(@Parameter(description = "ID del usuario", example = "7") @PathVariable Long id,
                               @Valid @RequestBody EditarUsuario datos) {
        return servicio.editar(id, datos);
    }

    @SecurityRequirement(name = "bearerAuth")
    @PatchMapping("/admin/usuarios/{id}/rol")
    @Operation(summary = "Cambiar rol", description = "Impide quitar el último acceso administrativo activo. Requiere ADMINISTRADOR.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CambiarRol.class), examples = @ExampleObject(value = "{\"rol\":\"OPERADOR\"}")))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Rol actualizado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UsuarioVista.class))),
            @ApiResponse(responseCode = "400", description = "Datos o ID inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Usuario inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Último administrador activo",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public UsuarioVista cambiarRol(@Parameter(description = "ID del usuario", example = "7") @PathVariable Long id,
                                   @Valid @RequestBody CambiarRol datos) {
        return servicio.cambiarRol(id, datos);
    }

    @SecurityRequirement(name = "bearerAuth")
    @PatchMapping("/admin/usuarios/{id}/actividad")
    @Operation(summary = "Activar o desactivar usuario", description = "Desactivación lógica; conserva el historial. Requiere ADMINISTRADOR.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CambiarActividad.class), examples = @ExampleObject(value = "{\"activo\":false}")))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Actividad actualizada",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UsuarioVista.class))),
            @ApiResponse(responseCode = "400", description = "Datos o ID inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Sin autenticación válida", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol no autorizado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(type = "object"))),
            @ApiResponse(responseCode = "404", description = "Usuario inexistente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Último administrador activo",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public UsuarioVista cambiarActividad(@Parameter(description = "ID del usuario", example = "7") @PathVariable Long id,
                                         @Valid @RequestBody CambiarActividad datos) {
        return servicio.cambiarActividad(id, datos);
    }
}
