package cl.elvolcan.service;

import cl.elvolcan.entity.RefreshToken;
import cl.elvolcan.entity.Usuario;
import cl.elvolcan.exception.NegocioException;
import cl.elvolcan.repository.RefreshTokenRepository;
import cl.elvolcan.repository.UsuarioRepository;
import cl.elvolcan.security.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AuthService {
    public record Tokens(String accessToken, String refreshToken, String username, String nombre, String rol) {
    }

    private final UsuarioRepository usuarios;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder encoder;
    private final TokenService tokenService;
    private final long refreshDays;

    public AuthService(UsuarioRepository usuarios,
                       RefreshTokenRepository refreshTokens,
                       PasswordEncoder encoder,
                       TokenService tokenService,
                       @Value("${app.jwt.refresh-days}") long refreshDays) {
        this.usuarios = usuarios;
        this.refreshTokens = refreshTokens;
        this.encoder = encoder;
        this.tokenService = tokenService;
        this.refreshDays = refreshDays;
    }

    @Transactional
    public Tokens login(String username, String password) {
        var usuario = usuarios.findByUsuario(username)
                .filter(Usuario::getActivo)
                .filter(cuenta -> encoder.matches(password, cuenta.getPasswordHash()))
                .orElseThrow(() -> new NegocioException(401, "CREDENCIALES_INVALIDAS", "Usuario o contraseña incorrectos."));
        return emitir(usuario);
    }

    @Transactional(noRollbackFor = NegocioException.class)
    public Tokens renovar(String raw) {
        var actual = refreshTokens.findByTokenHash(hash(raw))
                .orElseThrow(() -> new NegocioException(401, "REFRESH_INVALIDO", "Sesión no válida."));
        var usuario = actual.getUsuario();
        var expira = actual.getExpiraEn();
        refreshTokens.delete(actual);
        refreshTokens.flush();
        if (!expira.isAfter(Instant.now()) || !usuario.getActivo()) {
            throw new NegocioException(401, "REFRESH_INVALIDO", "Sesión no válida.");
        }
        return emitir(usuario);
    }

    @Transactional
    public void logout(String raw) {
        refreshTokens.findByTokenHash(hash(raw)).ifPresent(refreshTokens::delete);
    }

    private Tokens emitir(Usuario usuario) {
        var raw = UUID.randomUUID().toString() + UUID.randomUUID();
        var refreshToken = new RefreshToken();
        refreshToken.setTokenHash(hash(raw));
        refreshToken.setUsuario(usuario);
        refreshToken.setExpiraEn(Instant.now().plus(refreshDays, ChronoUnit.DAYS));
        refreshTokens.save(refreshToken);
        return new Tokens(tokenService.generar(usuario), raw, usuario.getUsuario(), usuario.getNombre(), usuario.getRol().name());
    }

    private static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
