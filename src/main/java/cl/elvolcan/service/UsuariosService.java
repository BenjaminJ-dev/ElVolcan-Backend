package cl.elvolcan.service;

import cl.elvolcan.dto.Contratos.CambiarActividad;
import cl.elvolcan.dto.Contratos.CambiarRol;
import cl.elvolcan.dto.Contratos.CrearUsuario;
import cl.elvolcan.dto.Contratos.EditarUsuario;
import cl.elvolcan.dto.Contratos.Registro;
import cl.elvolcan.dto.Contratos.UsuarioVista;
import cl.elvolcan.entity.Rol;
import cl.elvolcan.entity.Usuario;
import cl.elvolcan.exception.NegocioException;
import cl.elvolcan.repository.UsuarioRepository;
import cl.elvolcan.security.ActorActual;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UsuariosService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final ActorActual actor;

    public UsuariosService(UsuarioRepository usuarios, PasswordEncoder encoder, ActorActual actor) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.actor = actor;
    }

    public static UsuarioVista vista(Usuario usuario) {
        return new UsuarioVista(usuario.getId(), usuario.getUsuario(), usuario.getNombre(),
                usuario.getRol(), usuario.getActivo());
    }

    public UsuarioVista registrar(Registro datos) {
        validarPassword(datos.password());
        if (usuarios.existsByUsuario(datos.usuario())) {
            throw new NegocioException(409, "USUARIO_EXISTE", "Usuario ya registrado.");
        }
        var usuario = new Usuario();
        usuario.setUsuario(datos.usuario());
        usuario.setNombre(datos.nombre().trim());
        usuario.setPasswordHash(encoder.encode(datos.password()));
        usuario.setRol(Rol.CLIENTE);
        usuario.setActivo(true);
        return vista(usuarios.save(usuario));
    }

    @Transactional(readOnly = true)
    public List<UsuarioVista> listar() {
        actor.exigir(Rol.ADMINISTRADOR);
        return usuarios.findAll().stream().map(UsuariosService::vista).toList();
    }

    public UsuarioVista actual() {
        return vista(actor.usuario());
    }

    @Transactional(readOnly = true)
    public UsuarioVista obtener(Long id) {
        actor.exigir(Rol.ADMINISTRADOR);
        return vista(buscar(id));
    }

    public UsuarioVista crear(CrearUsuario datos) {
        actor.exigir(Rol.ADMINISTRADOR);
        validarPassword(datos.password());
        if (usuarios.existsByUsuario(datos.usuario())) {
            throw new NegocioException(409, "USUARIO_EXISTE", "Usuario ya registrado.");
        }
        var usuario = new Usuario();
        usuario.setUsuario(datos.usuario());
        usuario.setNombre(datos.nombre().trim());
        usuario.setPasswordHash(encoder.encode(datos.password()));
        usuario.setRol(datos.rol());
        usuario.setActivo(true);
        return vista(usuarios.save(usuario));
    }

    public UsuarioVista editar(Long id, EditarUsuario datos) {
        actor.exigir(Rol.ADMINISTRADOR);
        var usuario = buscar(id);
        usuario.setNombre(datos.nombre().trim());
        return vista(usuario);
    }

    public synchronized UsuarioVista cambiarRol(Long id, CambiarRol datos) {
        actor.exigir(Rol.ADMINISTRADOR);
        var usuario = buscar(id);
        protegerUltimoAdministrador(usuario, datos.rol() != Rol.ADMINISTRADOR);
        usuario.setRol(datos.rol());
        return vista(usuario);
    }

    public synchronized UsuarioVista cambiarActividad(Long id, CambiarActividad datos) {
        actor.exigir(Rol.ADMINISTRADOR);
        var usuario = buscar(id);
        protegerUltimoAdministrador(usuario, !datos.activo());
        usuario.setActivo(datos.activo());
        return vista(usuario);
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new NegocioException(404, "NO_EXISTE", "Usuario inexistente."));
    }

    private void protegerUltimoAdministrador(Usuario usuario, boolean pierdeAcceso) {
        if (pierdeAcceso && usuario.getActivo() && usuario.getRol() == Rol.ADMINISTRADOR
                && usuarios.countByRolAndActivoTrue(Rol.ADMINISTRADOR) <= 1) {
            throw new NegocioException(409, "ULTIMO_ADMINISTRADOR", "Debe permanecer un administrador activo.");
        }
    }

    private void validarPassword(String password) {
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new NegocioException(400, "PASSWORD_LARGO", "La clave excede 72 bytes UTF-8.");
        }
    }
}
