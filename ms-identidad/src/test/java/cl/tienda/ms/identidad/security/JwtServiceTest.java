package cl.tienda.ms.identidad.security;

import cl.tienda.ms.identidad.model.Rol;
import cl.tienda.ms.identidad.model.Usuario;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    String clave = "00112233445566778899aabbccddeeff00112233445566778899aabbccddeeff";
    String claveRefresh = "ffeeddccbbaa99887766554433221100ffeeddccbbaa99887766554433221100";
    JwtService servicio = new JwtService(clave, claveRefresh, 900000, 86400000);

    Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setCorreo("ana@correo.cl");
        usuario.setRol(Rol.cliente);
        return usuario;
    }

    @Test
    void generaUnTokenConElCorreoDelUsuario() {
        String token = servicio.generarToken(usuario());
        assertEquals("ana@correo.cl", servicio.validarToken(token).get("correo"));
    }

    @Test
    void unRefreshTokenNoSirveComoTokenDeAcceso() {
        String refresh = servicio.generarRefreshToken(usuario());
        assertThrows(Exception.class, () -> servicio.validarToken(refresh));
    }

    @Test
    void lasDosClavesDebenSerDistintas() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService(clave, clave, 900000, 86400000));
    }
}
