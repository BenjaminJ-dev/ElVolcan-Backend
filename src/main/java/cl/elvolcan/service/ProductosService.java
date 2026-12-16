package cl.elvolcan.service;

import cl.elvolcan.dto.Contratos.CrearProducto;
import cl.elvolcan.dto.Contratos.EditarProducto;
import cl.elvolcan.dto.Contratos.ProductoVista;
import cl.elvolcan.entity.Inventario;
import cl.elvolcan.entity.Producto;
import cl.elvolcan.entity.Rol;
import cl.elvolcan.exception.NegocioException;
import cl.elvolcan.repository.InventarioRepository;
import cl.elvolcan.repository.ProductoRepository;
import cl.elvolcan.security.ActorActual;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ProductosService {
    private final ProductoRepository productos;
    private final InventarioRepository inventarios;
    private final ActorActual actor;

    public ProductosService(ProductoRepository productos, InventarioRepository inventarios, ActorActual actor) {
        this.productos = productos;
        this.inventarios = inventarios;
        this.actor = actor;
    }

    public static ProductoVista vista(Producto producto) {
        return new ProductoVista(producto.getId(), producto.getNombre(), producto.getDescripcion(),
                producto.getPrecio(), producto.getActivo());
    }

    @Transactional(readOnly = true)
    public List<ProductoVista> listar(boolean todos) {
        if (todos) {
            actor.exigir(Rol.ADMINISTRADOR);
        }
        return productos.findAll().stream()
                .filter(producto -> todos || producto.getActivo())
                .map(ProductosService::vista)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductoVista obtener(String id) {
        return productos.findById(id)
                .filter(Producto::getActivo)
                .map(ProductosService::vista)
                .orElseThrow(() -> new NegocioException(404, "NO_EXISTE", "Producto no disponible."));
    }

    public ProductoVista crear(CrearProducto datos) {
        actor.exigir(Rol.ADMINISTRADOR);
        return insertar(datos);
    }

    public ProductoVista insertar(CrearProducto datos) {
        if (productos.existsById(datos.id())) {
            throw new NegocioException(409, "ID_DUPLICADO", "Identificador existente.");
        }
        var producto = new Producto();
        producto.setId(datos.id());
        producto.setNombre(datos.nombre().trim());
        producto.setDescripcion(datos.descripcion().trim());
        producto.setPrecio(datos.precio());
        producto.setActivo(true);
        productos.saveAndFlush(producto);
        var inventario = new Inventario();
        inventario.setProducto(producto);
        inventario.setStockFisico(datos.stock());
        inventarios.save(inventario);
        return vista(producto);
    }

    public ProductoVista editar(String id, EditarProducto datos) {
        actor.exigir(Rol.ADMINISTRADOR);
        var producto = bloquear(id);
        producto.setNombre(datos.nombre().trim());
        producto.setDescripcion(datos.descripcion().trim());
        producto.setPrecio(datos.precio());
        return vista(producto);
    }

    public void desactivar(String id) {
        actor.exigir(Rol.ADMINISTRADOR);
        bloquear(id).setActivo(false);
    }

    private Producto bloquear(String id) {
        return productos.bloquear(id)
                .orElseThrow(() -> new NegocioException(404, "NO_EXISTE", "Producto inexistente."));
    }
}
