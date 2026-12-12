package cl.elvolcan.service;

import cl.elvolcan.repository.*;
import cl.elvolcan.entity.*;
import cl.elvolcan.security.ActorActual;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.math.BigDecimal;

@Service
public class IndicadoresService {
    private final ProductoRepository productos;
    private final PedidoRepository pedidos;
    private final UsuarioRepository usuarios;
    private final ActorActual actor;
    private final InventarioService inventario;

    public IndicadoresService(ProductoRepository productos, PedidoRepository pedidos,
                              UsuarioRepository usuarios, ActorActual actor, InventarioService inventario) {
        this.productos = productos;
        this.pedidos = pedidos;
        this.usuarios = usuarios;
        this.actor = actor;
        this.inventario = inventario;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> obtener() {
        actor.exigir(Rol.ADMINISTRADOR);
        var lista = pedidos.findAll();
        Map<String, Object> indicadores = new LinkedHashMap<>();
        indicadores.put("productosActivos", productos.findAll().stream().filter(Producto::getActivo).count());
        indicadores.put("clientesRegistrados", usuarios.findAll().stream()
                .filter(usuario -> usuario.getRol() == Rol.CLIENTE).count());
        for (var estado : EstadoPedido.values()) {
            indicadores.put(estado.name(), lista.stream()
                    .filter(pedido -> pedido.getEstado() == estado).count());
        }
        indicadores.put("stockDisponible", inventario.listar().stream()
                .mapToLong(item -> item.disponible()).sum());
        indicadores.put("montoPedidosEntregados", lista.stream()
                .filter(pedido -> pedido.getEstado() == EstadoPedido.ENTREGADO)
                .map(pedido -> PedidosService.vista(pedido).total())
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        indicadores.put("nota", "El monto entregado no representa pagos cobrados.");
        return indicadores;
    }
}
