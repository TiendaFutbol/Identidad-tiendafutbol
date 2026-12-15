package cl.tienda.ms.identidad.service;

import cl.tienda.ms.identidad.dto.AuthResponse;
import cl.tienda.ms.identidad.dto.GoogleRegistroRequest;
import cl.tienda.ms.identidad.dto.GoogleVincularRequest;
import cl.tienda.ms.identidad.model.Rol;
import cl.tienda.ms.identidad.model.Usuario;
import cl.tienda.ms.identidad.repository.UsuarioRepository;
import cl.tienda.ms.identidad.security.GoogleTokenService;
import cl.tienda.ms.identidad.security.GoogleTokenService.IdentidadGoogle;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoogleAuthServiceTest {
    private GoogleTokenService google;
    private UsuarioRepository repository;
    private AuthService auth;
    private PasswordEncoder encoder;
    private GoogleAuthService service;
    private final IdentidadGoogle identidad = new IdentidadGoogle("sub-123", "Cliente@example.com", "Ana", "Pérez");

    @BeforeEach
    void preparar() {
        google = mock(GoogleTokenService.class);
        repository = mock(UsuarioRepository.class);
        auth = mock(AuthService.class);
        encoder = mock(PasswordEncoder.class);
        service = new GoogleAuthService(google, repository, auth, encoder);
        when(google.verificar("credencial")).thenReturn(identidad);
    }

    @Test
    void cuentaNuevaRequiereRegistroSinEmitirSesion() {
        when(repository.findByGoogleSub(identidad.sub())).thenReturn(Optional.empty());
        var respuesta = service.iniciarSesion("credencial");
        assertTrue(respuesta.requiereRegistro());
        assertNull(respuesta.auth());
        assertEquals("cliente@example.com", respuesta.correo());
        verifyNoInteractions(auth);
    }

    @Test
    void cuentaExistenteIniciaSesionPorSub() {
        Usuario usuario = new Usuario();
        usuario.setGoogleSub(identidad.sub());
        when(repository.findByGoogleSub(identidad.sub())).thenReturn(Optional.of(usuario));
        AuthResponse sesion = new AuthResponse("access", "refresh", "Bearer", 60, null);
        when(auth.emitirSesion(usuario)).thenReturn(sesion);
        var respuesta = service.iniciarSesion("credencial");
        assertFalse(respuesta.requiereRegistro());
        assertSame(sesion, respuesta.auth());
    }

    @Test
    void correoExistenteNoSeVinculaAutomaticamente() {
        when(repository.findByGoogleSub(identidad.sub())).thenReturn(Optional.empty());
        when(repository.existsByCorreoIgnoreCase("cliente@example.com")).thenReturn(true);
        var error = assertThrows(ResponseStatusException.class, () -> service.iniciarSesion("credencial"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verifyNoInteractions(auth);
    }

    @Test
    void registroAsignaClienteYCorreoVerificadoSinClaveFicticia() {
        when(repository.findByGoogleSub(identidad.sub())).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        service.registrar(new GoogleRegistroRequest("credencial", "12345678-5", "Ana", "Pérez", null, null, null));
        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repository).saveAndFlush(captor.capture());
        Usuario usuario = captor.getValue();
        assertEquals(Rol.cliente, usuario.getRol());
        assertEquals("cliente@example.com", usuario.getCorreo());
        assertEquals(identidad.sub(), usuario.getGoogleSub());
        assertNull(usuario.getClave());
        verify(auth).emitirSesion(usuario);
    }

    @Test
    void tokenInvalidoNoConsultaUsuarios() {
        when(google.verificar("invalido")).thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        assertThrows(ResponseStatusException.class, () -> service.iniciarSesion("invalido"));
        verifyNoInteractions(repository, auth);
    }

    @Test
    void vinculacionExigeClaveActual() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setClave("hash");
        usuario.setCorreo("cliente@example.com");
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        var error = assertThrows(ResponseStatusException.class, () ->
                service.vincular(1L, new GoogleVincularRequest("credencial", "incorrecta")));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        assertNull(usuario.getGoogleSub());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void vinculacionConClaveCorrectaConservaIdentidadLocal() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setClave("hash");
        usuario.setCorreo("cliente@example.com");
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(encoder.matches("correcta", "hash")).thenReturn(true);
        when(repository.findByGoogleSub(identidad.sub())).thenReturn(Optional.empty());
        service.vincular(1L, new GoogleVincularRequest("credencial", "correcta"));
        assertEquals(identidad.sub(), usuario.getGoogleSub());
        assertEquals("hash", usuario.getClave());
        assertEquals(1L, usuario.getId());
        verify(repository).saveAndFlush(usuario);
    }
}
