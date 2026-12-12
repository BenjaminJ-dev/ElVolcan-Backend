package cl.elvolcan.security;

import cl.elvolcan.entity.*;
import cl.elvolcan.repository.UsuarioRepository;
import cl.elvolcan.exception.NegocioException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class ActorActual {
    private final UsuarioRepository usuarios;

    public ActorActual(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    public Usuario usuario() {
        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()) {
            throw new NegocioException(401, "SIN_SESION", "Autenticacion requerida.");
        }
        return usuarios.findByUsuario(autenticacion.getName())
                .filter(Usuario::getActivo)
                .orElseThrow(() -> new NegocioException(401, "SIN_SESION", "Autenticacion requerida."));
    }

    public Usuario exigir(Rol... roles) {
        var usuario = usuario();
        for (var rol : roles) {
            if (usuario.getRol() == rol) {
                return usuario;
            }
        }
        throw new NegocioException(403, "SIN_PERMISO", "Rol no autorizado.");
    }
}
