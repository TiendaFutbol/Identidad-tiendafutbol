package cl.tienda.ms.identidad.dto;

import cl.tienda.ms.identidad.model.Usuario;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UsuarioResponseTest {
    @Test
    void cuentaTradicional() {
        Usuario usuario = new Usuario();
        usuario.setClave("hash-prueba");
        UsuarioResponse respuesta = UsuarioResponse.from(usuario);
        assertTrue(respuesta.tieneClave());
        assertFalse(respuesta.googleVinculado());
    }

    @Test
    void cuentaGoogleSinClaveLocal() {
        Usuario usuario = new Usuario();
        usuario.setGoogleSub("sub-prueba");
        UsuarioResponse respuesta = UsuarioResponse.from(usuario);
        assertFalse(respuesta.tieneClave());
        assertTrue(respuesta.googleVinculado());
    }

    @Test
    void cuentaConAmbosMetodos() {
        Usuario usuario = new Usuario();
        usuario.setClave("hash-prueba");
        usuario.setGoogleSub("sub-prueba");
        UsuarioResponse respuesta = UsuarioResponse.from(usuario);
        assertTrue(respuesta.tieneClave());
        assertTrue(respuesta.googleVinculado());
    }
}
