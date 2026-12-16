package cl.elvolcan.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import cl.elvolcan.entity.*;

public final class Contratos {
    private Contratos() {
    }

    public record CrearProducto(@NotBlank @Pattern(regexp = "[A-Z0-9_-]{1,40}") @Schema(example = "22KG") String id,
                                @NotBlank @Size(max = 150) String nombre,
                                @NotBlank @Size(max = 1000) String descripcion,
                                @NotNull @DecimalMin("1") @Digits(integer = 12, fraction = 0) @Schema(example = "22000") BigDecimal precio,
                                @NotNull @Min(0) @Schema(description = "Stock físico inicial", example = "10") Integer stock) {
    }

    public record EditarProducto(@NotBlank @Size(max = 150) String nombre,
                                 @NotBlank @Size(max = 1000) String descripcion,
                                 @NotNull @DecimalMin("1") @Digits(integer = 12, fraction = 0) BigDecimal precio) {
    }

    public record ProductoVista(String id, String nombre, String descripcion, BigDecimal precio, boolean activo) {
    }

    public record StockVista(String id, String nombre,
                             @Schema(description = "Stock físico en bodega") int total,
                             @Schema(description = "Unidades reservadas por pedidos pendientes o en camino") long comprometido,
                             @Schema(description = "Stock físico menos comprometido") long disponible) {
    }

    public record MovimientoVista(Long id, String productoId, int stockAnterior,
                                  int stockNuevo, String motivo, Instant fecha) {
    }

    public record ReponerStock(@NotNull @Min(1) Integer cantidad) {
    }

    public record AjustarStock(@NotNull @Min(0) Integer stockFisico,
                               @NotBlank @Size(max = 300) String motivo) {
    }

    public record Registro(@NotBlank @Pattern(regexp = "[a-zA-Z0-9_]{4,80}") String usuario,
                           @NotBlank @Size(max = 150) String nombre,
                           @NotBlank @Size(min = 6, max = 72) @Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY) String password) {
    }

    public record UsuarioVista(Long id, String usuario, String nombre, Rol rol, boolean activo) {
    }

    public record CrearUsuario(@NotBlank @Pattern(regexp = "[a-zA-Z0-9_]{4,80}") String usuario,
                               @NotBlank @Size(max = 150) String nombre,
                               @NotBlank @Size(min = 6, max = 72) @Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY) String password,
                               @NotNull Rol rol) {
    }

    public record EditarUsuario(@NotBlank @Size(max = 150) String nombre) {
    }

    public record CambiarRol(@NotNull Rol rol) {
    }

    public record CambiarActividad(@NotNull Boolean activo) {
    }

    public record Linea(@NotBlank @Schema(example = "5KG") String productoId,
                        @NotNull @Min(1) @Max(4) @Schema(example = "2") Integer cantidad,
                        @NotNull @DecimalMin("1") @Digits(integer = 12, fraction = 0) BigDecimal precioEsperado) {
    }

    public record CrearPedido(@NotBlank @Size(max = 150) String nombre,
                              @NotBlank @Pattern(regexp = "[0-9]{9}") String telefono,
                              @NotBlank @Size(max = 300) String direccion,
                              @NotEmpty @Size(max = 4) @Schema(description = "Entre uno y cuatro cilindros en total; un ítem por producto") List<@NotNull @Valid Linea> items) {
    }

    public record CambiarEstado(@NotNull EstadoPedido estado) {
    }

    public record DetalleVista(Long id, String cilindro, String nombre, int cantidad, BigDecimal precioUnitario,
                               boolean cancelado) {
    }

    public record PedidoVista(Long id, String usuario, String nombre, String telefono, String direccion,
                              EstadoPedido estado, Instant fecha, List<DetalleVista> items, BigDecimal total) {
    }
}
