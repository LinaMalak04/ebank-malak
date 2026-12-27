package ma.enset.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;

/** Obtient auprès de Keycloak le jeton du serveur MCP (client credentials, rôle BOT). */
@Component
public class JetonService {
    private final RestClient http;
    private final String url;
    private final String id;
    private final String secret;
    private String jeton;
    private Instant expireLe = Instant.EPOCH;

    public JetonService(RestClient http, @Value("${app.keycloak.token-url}") String url,
                        @Value("${app.keycloak.client-id}") String id,
                        @Value("${app.keycloak.client-secret}") String secret) {
        this.http = http;
        this.url = url;
        this.id = id;
        this.secret = secret;
    }

    public synchronized String jeton() {
        if (Instant.now().isAfter(expireLe)) {
            var corps = new LinkedMultiValueMap<String, String>();
            corps.add("grant_type", "client_credentials");
            corps.add("client_id", id);
            corps.add("client_secret", secret);
            JsonNode r = http.post().uri(url).contentType(MediaType.APPLICATION_FORM_URLENCODED).body(corps)
                    .retrieve().body(JsonNode.class);
            jeton = r.get("access_token").asText();
            // Renouvelé 30 secondes avant la fin
            expireLe = Instant.now().plusSeconds(r.get("expires_in").asLong() - 30);
        }
        return jeton;
    }
}
