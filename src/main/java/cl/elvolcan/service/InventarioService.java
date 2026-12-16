package cl.elvolcan.service;

import cl.elvolcan.dto.Contratos.AjustarStock;
import cl.elvolcan.dto.Contratos.MovimientoVista;
import cl.elvolcan.dto.Contratos.ReponerStock;
import cl.elvolcan.dto.Contratos.StockVista;
import cl.elvolcan.entity.EstadoPedido;
import cl.elvolcan.entity.Inventario;
import cl.elvolcan.entity.MovimientoInventario;
import cl.elvolcan.entity.Rol;
import cl.elvolcan.exception.NegocioException;
import cl.elvolcan.repository.DetallePedidoRepository;
import cl.elvolcan.repository.InventarioRepository;
import cl.elvolcan.repository.MovimientoInventarioRepository;
import cl.elvolcan.repository.ProductoRepository;
import cl.elvolcan.security.ActorActual;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class InventarioService {
    private final InventarioRepository inventarios;
    private final DetallePedidoRepository detalles;
    private final ActorActual actor;
    private final ProductoRepository productos;
    private final MovimientoInventarioRepository movimientos;

    public InventarioService(InventarioRepository inventarios, DetallePedidoRepository detalles, ActorActual actor,
                             ProductoRepository productos, MovimientoInventarioRepository movimientos) {
        this.inventarios = inventarios;
        this.detalles = detalles;
        this.actor = actor;
        this.productos = productos;
        this.movimientos = movimientos;
    }

    public long comprometido(String id) {
        return detalles.comprometido(id, List.of(EstadoPedido.PENDIENTE, EstadoPedido.EN_CAMINO));
    }

    @Transactional(readOnly = true)
    public List<StockVista> listar() {
        actor.exigir(Rol.OPERADOR, Rol.ADMINISTRADOR);
        return inventarios.findAll().stream().map(this::vista).toList();
    }

    @Transactional(readOnly = true)
    public List<MovimientoVista> movimientosRecientes() {
        actor.exigir(Rol.OPERADOR, Rol.ADMINISTRADOR);
        return movimientos.findTop20ByOrderByFechaDescIdDesc().stream()
                .map(movimiento -> new MovimientoVista(movimiento.getId(), movimiento.getProducto().getId(),
                        movimiento.getStockAnterior(), movimiento.getStockNuevo(),
                        movimiento.getMotivo(), movimiento.getFecha()))
                .toList();
    }

    @Transactional(readOnly = true)
    public StockVista obtener(String id) {
        actor.exigir(Rol.OPERADOR, Rol.ADMINISTRADOR);
        return vista(inventarios.findById(id)
                .orElseThrow(() -> new NegocioException(404, "NO_EXISTE", "Inventario inexistente.")));
    }

    @Transactional
    public StockVista reponer(String id, ReponerStock datos) {
        actor.exigir(Rol.OPERADOR, Rol.ADMINISTRADOR);
        var inventario = bloquear(id);
        int nuevo;
        try {
            nuevo = Math.addExact(inventario.getStockFisico(), datos.cantidad());
        } catch (ArithmeticException e) {
            throw new NegocioException(400, "STOCK_INVALIDO", "Stock fuera de rango.");
        }
        guardarMovimiento(inventario, nuevo, "Reposición de " + datos.cantidad() + " cilindros");
        return vista(inventario);
    }

    @Transactional
    public StockVista ajustar(String id, AjustarStock datos) {
        actor.exigir(Rol.OPERADOR, Rol.ADMINISTRADOR);
        var inventario = bloquear(id);
        if (datos.stockFisico() < comprometido(id)) {
            throw new NegocioException(409, "STOCK_COMPROMETIDO", "El stock físico no puede ser menor al comprometido.");
        }
        guardarMovimiento(inventario, datos.stockFisico(), datos.motivo().trim());
        return vista(inventario);
    }

    private Inventario bloquear(String id) {
        productos.bloquear(id)
                .orElseThrow(() -> new NegocioException(404, "NO_EXISTE", "Producto inexistente."));
        return inventarios.bloquear(id)
                .orElseThrow(() -> new NegocioException(404, "NO_EXISTE", "Inventario inexistente."));
    }

    private StockVista vista(Inventario inventario) {
        long reservado = comprometido(inventario.getProductoId());
        return new StockVista(inventario.getProductoId(), inventario.getProducto().getNombre(),
                inventario.getStockFisico(), reservado, inventario.getStockFisico() - reservado);
    }

    private void guardarMovimiento(Inventario inventario, int nuevoStock, String motivo) {
        var movimiento = new MovimientoInventario();
        movimiento.setProducto(inventario.getProducto());
        movimiento.setStockAnterior(inventario.getStockFisico());
        movimiento.setStockNuevo(nuevoStock);
        movimiento.setMotivo(motivo);
        movimiento.setFecha(Instant.now());
        inventario.setStockFisico(nuevoStock);
        movimientos.save(movimiento);
    }
}
