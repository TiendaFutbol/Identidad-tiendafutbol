package cl.tienda.ms.identidad.service;

import cl.tienda.ms.identidad.dto.AuthResponse;
import cl.tienda.ms.identidad.dto.GoogleAuthResponse;
import cl.tienda.ms.identidad.dto.GoogleRegistroRequest;
import cl.tienda.ms.identidad.dto.GoogleVincularRequest;
import cl.tienda.ms.identidad.model.Rol;
import cl.tienda.ms.identidad.model.Usuario;
import cl.tienda.ms.identidad.repository.UsuarioRepository;
import cl.tienda.ms.identidad.security.GoogleTokenService;
import cl.tienda.ms.identidad.security.GoogleTokenService.IdentidadGoogle;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GoogleAuthService {
    private final GoogleTokenService googleTokenService;
    private final UsuarioRepository usuarioRepository;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;

    public GoogleAuthService(GoogleTokenService googleTokenService, UsuarioRepository usuarioRepository,
            AuthService authService, PasswordEncoder passwordEncoder) {
        this.googleTokenService = googleTokenService;
        this.usuarioRepository = usuarioRepository;
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public GoogleAuthResponse iniciarSesion(String credential) {
        IdentidadGoogle identidad = googleTokenService.verificar(credential);
        Usuario usuario = usuarioRepository.findByGoogleSub(identidad.sub()).orElse(null);
        if (usuario != null) {
            return new GoogleAuthResponse(false, authService.emitirSesion(usuario), null, null, null);
        }
        String correo = UsuarioService.normalizarCorreo(identidad.correo());
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw cuentaExistente();
        }
        return new GoogleAuthResponse(true, null, correo, identidad.nombre(), identidad.apellido());
    }

    @Transactional
    public AuthResponse registrar(GoogleRegistroRequest request) {
        IdentidadGoogle identidad = googleTokenService.verificar(request.credential());
        String correo = UsuarioService.normalizarCorreo(identidad.correo());
        if (usuarioRepository.findByGoogleSub(identidad.sub()).isPresent()
                || usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw cuentaExistente();
        }
        Usuario usuario = new Usuario();
        usuario.setRun(request.run().trim());
        usuario.setNombre(request.nombre().trim());
        usuario.setApellido(request.apellido().trim());
        usuario.setCorreo(correo);
        usuario.setFechaNacimiento(request.fechaNacimiento());
        usuario.setComunaId(request.comunaId());
        usuario.setDireccion(request.direccion() == null ? null : request.direccion().trim());
        usuario.setRol(Rol.cliente);
        usuario.setGoogleSub(identidad.sub());
        usuario.setClave(null);
        Usuario guardado = usuarioRepository.saveAndFlush(usuario);
        return authService.emitirSesion(guardado);
    }

    @Transactional
    public void vincular(Long usuarioId, GoogleVincularRequest request) {
        IdentidadGoogle identidad = googleTokenService.verificar(request.credential());
        Usuario usuario = usuarioRepository.findById(usuarioId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión inválida"));
        if (usuario.getClave() == null || usuario.getClave().startsWith("REEMPLAZAR_")
                || !UsuarioService.claveValida(request.claveActual())
                || !passwordEncoder.matches(request.claveActual(), usuario.getClave())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Contraseña actual incorrecta");
        }
        if (!UsuarioService.normalizarCorreo(identidad.correo()).equals(
                UsuarioService.normalizarCorreo(usuario.getCorreo()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo de Google no coincide con tu cuenta");
        }
        if (usuario.getGoogleSub() != null && !usuario.getGoogleSub().equals(identidad.sub())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe otra cuenta Google vinculada");
        }
        if (usuarioRepository.findByGoogleSub(identidad.sub())
                .filter(encontrado -> !encontrado.getId().equals(usuarioId)).isPresent()) {
            throw cuentaExistente();
        }
        usuario.setGoogleSub(identidad.sub());
        usuarioRepository.saveAndFlush(usuario);
    }

    private ResponseStatusException cuentaExistente() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "La cuenta ya existe. Inicia sesión con tu método habitual para vincular Google si corresponde");
    }
}
