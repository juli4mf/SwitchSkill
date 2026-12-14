package switchskillbackend.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TokenService {

    private static final String HMAC_ALG = "HmacSHA256";
    private final byte[] secretBytes;
    private final long expirationSeconds;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public TokenService(
            @Value("${switchskill.auth.secret:}") String configuredSecret,
            @Value("${switchskill.auth.expiration-hours:24}") long expirationHours) {
        if (configuredSecret != null && configuredSecret.trim().length() >= 16) {
            this.secretBytes = configuredSecret.trim().getBytes(StandardCharsets.UTF_8);
        } else {
            byte[] random = new byte[32];
            new SecureRandom().nextBytes(random);
            this.secretBytes = random;
        }
        this.expirationSeconds = Math.max(1, expirationHours) * 3600L;
    }

    public String gerarToken(int usuarioId, String email) {
        try {
            long exp = Instant.now().getEpochSecond() + expirationSeconds;
            String payloadJson = objectMapper.writeValueAsString(Map.of(
                    "uid", usuarioId,
                    "email", email,
                    "exp", exp
            ));
            String payloadB64 = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
            String assinaturaB64 = assinar(payloadB64);
            return payloadB64 + "." + assinaturaB64;
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao gerar token de sessão.", e);
        }
    }

    public Integer validarEExtrairUsuarioId(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String[] partes = token.split("\\.");
        if (partes.length != 2) {
            return null;
        }

        try {
            String esperado = assinar(partes[0]);
            if (!MessageDigest.isEqual(
                    esperado.getBytes(StandardCharsets.UTF_8),
                    partes[1].getBytes(StandardCharsets.UTF_8))) {
                return null;
            }
            byte[] jsonBytes = Base64.getUrlDecoder().decode(partes[0]);
            JsonNode node = objectMapper.readTree(jsonBytes);
            long exp = node.path("exp").asLong(0);
            if (exp < Instant.now().getEpochSecond()) {
                return null;
            }
            int uid = node.path("uid").asInt(0);
            return uid > 0 ? uid : null;
        } catch (Exception e) {
            return null;
        }
    }

    private String assinar(String dados) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALG);
        mac.init(new SecretKeySpec(secretBytes, HMAC_ALG));
        byte[] rawHmac = mac.doFinal(dados.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(rawHmac);
    }
}
