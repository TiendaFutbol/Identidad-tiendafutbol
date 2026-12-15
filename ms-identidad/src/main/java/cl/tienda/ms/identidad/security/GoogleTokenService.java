package cl.tienda.ms.identidad.security;

import java.time.Instant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GoogleTokenService {
    private static final String GOOGLE_JWKS = "https://www.googleapis.com/oauth2/v3/certs";
    private final String clientId;
    private final JwtDecoder decoder;

    @Autowired
    public GoogleTokenService(@Value("${app.google.client-id}") String clientId) {
        this(clientId, crearDecoder());
    }

    // Permite verificar la lógica con un decodificador de prueba sin llamar a Google.
    GoogleTokenService(String clientId, JwtDecoder decoder) {
        this.clientId = clientId.trim();
        this.decoder = decoder;
    }

    private static NimbusJwtDecoder crearDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(GOOGLE_JWKS).build();
        decoder.setJwtValidator(JwtValidators.createDefault());
        return decoder;
    }

    public IdentidadGoogle verificar(String credential) {
        if (clientId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Autenticación con Google no configurada");
        }
        if (credential == null || credential.isBlank()) {
            throw tokenInvalido();
        }
        try {
            return validarIdentidad(decoder.decode(credential));
        } catch (JwtException | IllegalArgumentException ex) {
            throw tokenInvalido();
        }
    }

    private IdentidadGoogle validarIdentidad(Jwt token) {
        String emisor = token.getClaimAsString("iss");
        String correo = token.getClaimAsString("email");
        String identificador = token.getSubject();
        String autorizado = token.getClaimAsString("azp");
        boolean emisorValido = "https://accounts.google.com".equals(emisor)
                || "accounts.google.com".equals(emisor);
        if (!emisorValido || token.getAudience() == null
                || !token.getAudience().contains(clientId)
                || (autorizado != null && !clientId.equals(autorizado))
                || (token.getAudience().size() > 1 && autorizado == null)
                || token.getExpiresAt() == null || !token.getExpiresAt().isAfter(Instant.now())
                || identificador == null || identificador.isBlank() || identificador.length() > 255
                || correo == null || correo.isBlank() || correo.length() > 150
                || !Boolean.TRUE.equals(token.getClaimAsBoolean("email_verified"))) {
            throw tokenInvalido();
        }
        return new IdentidadGoogle(identificador, correo,
                token.getClaimAsString("given_name"), token.getClaimAsString("family_name"));
    }

    private ResponseStatusException tokenInvalido() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credencial de Google inválida o vencida");
    }

    public record IdentidadGoogle(String sub, String correo, String nombre, String apellido) {} 
}
