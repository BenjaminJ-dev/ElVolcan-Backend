package cl.elvolcan.config;

import cl.elvolcan.dto.Contratos.CrearProducto;
import cl.elvolcan.entity.Rol;
import cl.elvolcan.entity.Usuario;
import cl.elvolcan.repository.ProductoRepository;
import cl.elvolcan.repository.UsuarioRepository;
import cl.elvolcan.service.ProductosService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
public class DatosIniciales implements CommandLineRunner {
    private final ProductosService productos;
    private final ProductoRepository productosRepository;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String adminPassword;
    private final String operadorPassword;

    public DatosIniciales(ProductosService productos,
                         ProductoRepository productosRepository,
                         UsuarioRepository usuarios,
                         PasswordEncoder encoder,
                         @Value("${BOOTSTRAP_ADMIN_PASSWORD:}") String adminPassword,
                         @Value("${BOOTSTRAP_OPERADOR_PASSWORD:}") String operadorPassword) {
        this.productos = productos;
        this.productosRepository = productosRepository;
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.adminPassword = adminPassword;
        this.operadorPassword = operadorPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        inicial("5KG", "Ideal para uso residencial", 6000, 25);
        inicial("11KG", "Cilindro estandar para el hogar", 11000, 30);
        inicial("15KG", "Para hogares de mayor consumo", 14500, 20);
        inicial("45KG", "Uso comercial", 40000, 8);
        cuenta("admin", Rol.ADMINISTRADOR, adminPassword);
        cuenta("operador", Rol.OPERADOR, operadorPassword);
    }

    private void inicial(String id, String descripcion, int precio, int stock) {
        if (!productosRepository.existsById(id)) {
            productos.insertar(new CrearProducto(id, "Cilindro GLP " + id, descripcion, BigDecimal.valueOf(precio), stock));
        }
    }

    private void cuenta(String nombre, Rol rol, String password) {
        if (password.isBlank() || usuarios.existsByUsuario(nombre)) {
            return;
        }
        if (password.length() < 6) {
            throw new IllegalArgumentException("La clave inicial debe tener al menos seis caracteres");
        }
        var usuario = new Usuario();
        usuario.setUsuario(nombre);
        usuario.setNombre(nombre);
        usuario.setRol(rol);
        usuario.setActivo(true);
        usuario.setPasswordHash(encoder.encode(password));
        usuarios.save(usuario);
    }
}
