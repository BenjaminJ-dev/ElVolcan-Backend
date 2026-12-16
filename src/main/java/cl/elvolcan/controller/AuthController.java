package cl.elvolcan.controller;

import cl.elvolcan.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ProblemDetail;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.media.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Inicio, renovación y cierre de sesión. No requieren Bearer JWT.")
public class AuthController {
    public record Login(@NotBlank String usuario,
                        @NotBlank @Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY) String password) {
    }

    public record Refresh(@NotBlank String refreshToken) {
    }

    private final AuthService auth;

    public AuthController(AuthService a) {
        auth = a;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Devuelve tokens para una cuenta activa con credenciales válidas.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Login.class),
                    examples = @ExampleObject(value = "{\"usuario\":\"cliente1\",\"password\":\"clave-de-ejemplo\"}")))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Sesión iniciada",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthService.Tokens.class))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Credenciales incorrectas o cuenta inactiva", content = @Content)})
    public AuthService.Tokens login(@Valid @RequestBody Login d) {
        return auth.login(d.usuario(), d.password());
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar sesión", description = "Consume el refresh token vigente y entrega un par nuevo.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Refresh.class)))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Tokens renovados",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthService.Tokens.class))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Refresh token inválido o cuenta inactiva", content = @Content)})
    public AuthService.Tokens renovar(@Valid @RequestBody Refresh d) {
        return auth.renovar(d.refreshToken());
    }

    @PostMapping("/logout")
    @Operation(summary = "Cerrar sesión", description = "Invalida el refresh token enviado, si existe.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Refresh.class)))
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Solicitud procesada sin contenido"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<Void> salir(@Valid @RequestBody Refresh d) {
        auth.logout(d.refreshToken());
        return ResponseEntity.noContent().build();
    }
}
