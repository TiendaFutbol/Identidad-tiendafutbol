package cl.tienda.ms.identidad.service;

import cl.tienda.ms.identidad.dto.AuthResponse;
import cl.tienda.ms.identidad.dto.LoginRequest;
import cl.tienda.ms.identidad.dto.RefreshRequest;
import cl.tienda.ms.identidad.dto.UsuarioResponse;
import cl.tienda.ms.identidad.model.Usuario;
import cl.tienda.ms.identidad.repository.UsuarioRepository;
import cl.tienda.ms.identidad.security.JwtService;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class AuthService {
    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final String dummyHash;

    public AuthService(UsuarioRepository repository, PasswordEncoder encoder, JwtService jwt) {
        this.repository = repository;
        this.encoder = encoder;
        this.jwt = jwt;
        this.dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    public AuthResponse login(LoginRequest request) {
        if (!UsuarioService.claveValida(request.clave())) {
            throw credencialesInvalidas();
        }
        Usuario usuario = repository.findByCorreoIgnoreCase(
                UsuarioService.normalizarCorreo(request.correo())).orElse(null);
        boolean tieneClave = usuario != null && usuario.getClave() != null
                && !usuario.getClave().startsWith("REEMPLAZAR_");
        String hash = tieneClave ? usuario.getClave() : dummyHash;
        boolean coincide = encoder.matches(request.clave(), hash);
        if (!tieneClave || !coincide) {
            throw credencialesInvalidas();
        }
        return emitirSesion(usuario);
    }

    public AuthResponse emitirSesion(Usuario usuario) {
        return respuesta(usuario, jwt.generarRefreshToken(usuario));
    }

    public AuthResponse refresh(RefreshRequest request) {
        Long id;
        try {
            id = jwt.validarRefreshToken(request.refreshToken());
        } catch (JwtException | IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token inválido o vencido");
        }
        Usuario usuario = repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión inválida"));
        return respuesta(usuario, request.refreshToken());
    }

    private AuthResponse respuesta(Usuario usuario, String refresh) {
        return new AuthResponse(jwt.generarToken(usuario), refresh, "Bearer",
                jwt.getExpiresIn(), UsuarioResponse.from(usuario));
    }

    private ResponseStatusException credencialesInvalidas() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o clave incorrectos");
    }
}
