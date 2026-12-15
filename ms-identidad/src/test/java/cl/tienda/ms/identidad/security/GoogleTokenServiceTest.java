package cl.tienda.ms.identidad.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GoogleTokenServiceTest {
    private static final String CLIENT_ID = "cliente-prueba.apps.googleusercontent.com";
    private static KeyPair claves;
    private GoogleTokenService service;

    @BeforeAll
    static void crearClaves() throws Exception {
        KeyPairGenerator generador = KeyPairGenerator.getInstance("RSA");
        generador.initialize(2048);
        claves = generador.generateKeyPair();
    }

    @BeforeEach
    void preparar() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) claves.getPublic()).build();
        service = new GoogleTokenService(CLIENT_ID, decoder);
    }

    private String token(KeyPair firma, String audiencia, String emisor, boolean verificado, Instant vencimiento) {
        return Jwts.builder()
                .setSubject("google-sub-prueba")
                .setIssuer(emisor)
                .setAudience(audiencia)
                .setIssuedAt(Date.from(Instant.now().minusSeconds(120)))
                .setExpiration(Date.from(vencimiento))
                .claim("email", "cliente@example.com")
                .claim("email_verified", verificado)
                .claim("given_name", "Ana")
                .claim("family_name", "Perez")
                .signWith(firma.getPrivate(), SignatureAlgorithm.RS256)
                .compact();
    }

    private void comprobarRechazo(String credencial) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.verificar(credencial));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
    }

    @Test
    void aceptaTokenFirmadoConIdentidadValida() {
        String credencial = token(claves, CLIENT_ID, "https://accounts.google.com", true, Instant.now().plusSeconds(300));
        assertEquals("google-sub-prueba", service.verificar(credencial).sub());
        assertEquals("cliente@example.com", service.verificar(credencial).correo());
    }

    @Test
    void rechazaAudienciaDistinta() {
        comprobarRechazo(token(claves, "otro-cliente", "https://accounts.google.com", true, Instant.now().plusSeconds(300)));
    }

    @Test
    void rechazaEmisorDistinto() {
        comprobarRechazo(token(claves, CLIENT_ID, "https://example.com", true, Instant.now().plusSeconds(300)));
    }

    @Test
    void rechazaCorreoNoVerificado() {
        comprobarRechazo(token(claves, CLIENT_ID, "https://accounts.google.com", false, Instant.now().plusSeconds(300)));
    }

    @Test
    void rechazaTokenVencido() {
        comprobarRechazo(token(claves, CLIENT_ID, "https://accounts.google.com", true, Instant.now().minusSeconds(90)));
    }

    @Test
    void rechazaFirmaAjena() throws Exception {
        KeyPairGenerator generador = KeyPairGenerator.getInstance("RSA");
        generador.initialize(2048);
        comprobarRechazo(token(generador.generateKeyPair(), CLIENT_ID, "https://accounts.google.com", true, Instant.now().plusSeconds(300)));
    }
}
