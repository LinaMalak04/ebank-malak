package ma.enset.bot;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Client MCP du bot : chaque méthode appelle un outil du serveur MCP. */
@Component
public class OutilsCreditMcp implements OutilsCredit {
    private static final Logger log = LoggerFactory.getLogger(OutilsCreditMcp.class);

    private final ObjectMapper json;
    private final String url;

    public OutilsCreditMcp(ObjectMapper json, @Value("${app.mcp-url}") String url) {
        this.json = json;
        this.url = url;
    }

    @Override
    public Reponse associer(String code, long chatId) {
        return appeler("associerCompte", Map.of("code", code, "chatId", chatId));
    }

    @Override
    public Reponse deposer(long chatId, BigDecimal montant, int dureeMois) {
        return appeler("deposerDemandeCredit", Map.of("chatId", chatId, "montant", montant, "dureeMois", dureeMois));
    }

    @Override
    public Reponse suivre(long chatId) {
        return appeler("suivreDemandes", Map.of("chatId", chatId));
    }

    private Reponse appeler(String outil, Map<String, Object> arguments) {
        var transport = HttpClientStreamableHttpTransport.builder(url).endpoint("/mcp").build();
        try (var client = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(20)).build()) {
            client.initialize();
            var resultat = client.callTool(new McpSchema.CallToolRequest(outil, arguments));
            String texte = ((McpSchema.TextContent) resultat.content().get(0)).text();
            if (Boolean.TRUE.equals(resultat.isError())) {
                throw new IllegalStateException(texte);
            }
            log.info("Outil MCP {} appelé", outil);
            return json.readValue(texte, Reponse.class);
        } catch (Exception e) {
            log.error("Outil MCP {} en échec : {}", outil, e.getMessage());
            return new Reponse(false, "Le service de crédit est momentanément indisponible.", List.of());
        }
    }
}
