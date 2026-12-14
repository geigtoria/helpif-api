package br.edu.ifrn.helpif_api.security;

import br.edu.ifrn.helpif_api.entities.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Service
public class TokenService {
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final long ttl;

    public TokenService(@Value("${JWT_SECRET:}") String secret, @Value("${JWT_TTL:3600}") long ttl) {
        byte[] bytes = secret.isBlank() ? new SecureRandom().generateSeed(32) : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32 || ttl <= 0) throw new IllegalArgumentException("Configuração JWT inválida");
        var key = new SecretKeySpec(bytes, "HmacSHA256");
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        decoder = NimbusJwtDecoder.withSecretKey(key).build();
        this.ttl = ttl;
    }

    public String emitir(Usuario usuario) {
        var agora = Instant.now();
        var claims = JwtClaimsSet.builder().subject(usuario.getEmail())
                .claim("perfil", usuario.getTipo().name()).claim("uid", usuario.getId())
                .issuedAt(agora).expiresAt(agora.plusSeconds(ttl)).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    public Jwt validar(String token) {
        Jwt jwt = decoder.decode(token);
        if (jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(Instant.now()))
            throw new BadJwtException("Token expirado");
        return jwt;
    }
}
