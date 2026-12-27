package ma.enset.mcp;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Outils MCP. Ils transmettent au microservice crédit, qui valide et retrouve le client à partir du chatId. */
@Component
public class CreditTools {
    private static final Logger log = LoggerFactory.getLogger(CreditTools.class);

    private final RestClient http;
    private final JetonService jetons;
    private final ObjectMapper json;
    private final String gateway;

    public CreditTools(RestClient http, JetonService jetons, ObjectMapper json, @Value("${app.gateway-url}") String gateway) {
        this.http = http;
        this.jetons = jetons;
        this.json = json;
        this.gateway = gateway;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Demande(String reference, BigDecimal montant, int dureeMois, String statut, String motif) {
    }

    /** Si succes vaut false, message explique le problème en termes compréhensibles par le client. */
    public record Reponse(boolean succes, String message, List<Demande> demandes) {
    }

    @Tool(description = "Associe une conversation Telegram au client E-Bank qui a généré ce code dans Angular")
    public Reponse associerCompte(@ToolParam(description = "code à usage unique") String code,
                                  @ToolParam(description = "identifiant de la conversation Telegram") Long chatId) {
        return executer(() -> {
            JsonNode r = http.post().uri(gateway + "/api/telegram/associations")
                    .headers(h -> h.setBearerAuth(jetons.jeton())).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("code", code, "chatId", chatId)).retrieve().body(JsonNode.class);
            return new Reponse(true, r.get("clientNom").asText(), List.of());
        });
    }

    @Tool(description = "Dépose une demande de crédit. À appeler uniquement après la confirmation explicite du client")
    public Reponse deposerDemandeCredit(@ToolParam(description = "identifiant de la conversation Telegram") Long chatId,
                                        @ToolParam(description = "montant du crédit") BigDecimal montant,
                                        @ToolParam(description = "durée en mois") Integer dureeMois) {
        return executer(() -> {
            Demande d = http.post().uri(gateway + "/api/telegram/credits")
                    .headers(h -> h.setBearerAuth(jetons.jeton())).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chatId", chatId, "montant", montant, "dureeMois", dureeMois))
                    .retrieve().body(Demande.class);
            return new Reponse(true, d.reference(), List.of(d));
        });
    }

    @Tool(description = "Liste les demandes de crédit du client associé à cette conversation, avec leur statut")
    public Reponse suivreDemandes(@ToolParam(description = "identifiant de la conversation Telegram") Long chatId) {
        return executer(() -> {
            Demande[] liste = http.get().uri(gateway + "/api/telegram/credits?chatId={id}", chatId)
                    .headers(h -> h.setBearerAuth(jetons.jeton())).retrieve().body(Demande[].class);
            return new Reponse(true, "", List.of(liste));
        });
    }

    private Reponse executer(Supplier<Reponse> appel) {
        try {
            return appel.get();
        } catch (HttpClientErrorException.BadRequest | HttpClientErrorException.NotFound e) {
            return new Reponse(false, detail(e), List.of());
        } catch (RestClientException e) {
            log.error("Appel au service crédit impossible : {}", e.getMessage());
            return new Reponse(false, "Le service de crédit est momentanément indisponible.", List.of());
        }
    }

    /** Message métier renvoyé par le microservice (champ "detail"). */
    private String detail(HttpClientErrorException e) {
        try {
            JsonNode d = json.readTree(e.getResponseBodyAsByteArray()).path("detail");
            if (d.isTextual()) return d.asText();
        } catch (Exception ignore) {
            // réponse sans JSON
        }
        return "La demande n'a pas pu être traitée.";
    }
}
