package cl.tienda.ms.identidad.service;

import cl.tienda.ms.identidad.dto.LoginRequest;
import cl.tienda.ms.identidad.model.Usuario;
import cl.tienda.ms.identidad.repository.UsuarioRepository;
import cl.tienda.ms.identidad.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceGoogleCompatibilidadTest {
    @Test
    void cuentaSinClaveLocalRechazaLoginTradicionalSinNullPointerException() {
        UsuarioRepository repository = mock(UsuarioRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        JwtService jwt = mock(JwtService.class);
        when(encoder.encode(anyString())).thenReturn("dummy-hash");
        Usuario usuario = new Usuario();
        usuario.setGoogleSub("sub-123");
        when(repository.findByCorreoIgnoreCase("cliente@example.com")).thenReturn(Optional.of(usuario));
        AuthService service = new AuthService(repository, encoder, jwt);
        var error = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("cliente@example.com", "cualquierclave")));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        verify(encoder).matches("cualquierclave", "dummy-hash");
        verifyNoInteractions(jwt);
    }
}
