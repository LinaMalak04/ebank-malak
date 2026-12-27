package ma.enset.bot;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

/** Lit les messages Telegram (long polling) et envoie les réponses. */
@Component
public class TelegramClient {
    private static final Logger log = LoggerFactory.getLogger(TelegramClient.class);

    private final RestClient http;
    private final Conversations conversations;
    private long prochain = 0;

    public TelegramClient(Conversations conversations, @Value("${telegram.token}") String token,
                          @Value("${telegram.api-url}") String api) {
        if (token.isBlank()) {
            throw new IllegalStateException("Définissez la variable TELEGRAM_BOT_TOKEN avec le token de @BotFather");
        }
        var fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(Duration.ofSeconds(5));
        fabrique.setReadTimeout(Duration.ofSeconds(40));
        this.http = RestClient.builder().requestFactory(fabrique).baseUrl(api + "/bot" + token).build();
        this.conversations = conversations;
    }

    @Scheduled(fixedDelay = 500)
    void lire() {
        try {
            JsonNode r = http.get().uri("/getUpdates?timeout=25&offset={o}", prochain).retrieve().body(JsonNode.class);
            for (JsonNode maj : r.path("result")) {
                prochain = maj.get("update_id").asLong() + 1;
                traiter(maj.path("message"));
            }
        } catch (Exception e) {
            // L'adresse contient le token : on ne journalise que le type d'erreur
            log.warn("Telegram injoignable ({})", e.getClass().getSimpleName());
            pause();
        }
    }

    private void traiter(JsonNode message) {
        // Conversations privées seulement : dans un groupe, le chatId serait partagé par plusieurs personnes
        if (!message.path("text").isTextual() || !"private".equals(message.path("chat").path("type").asText())) return;
        long chatId = message.path("chat").path("id").asLong();
        String reponse;
        try {
            reponse = conversations.repondre(chatId, message.get("text").asText());
        } catch (RuntimeException e) {
            log.error("Message non traité", e);
            reponse = "Une erreur est survenue. Réessayez plus tard.";
        }
        try {
            http.post().uri("/sendMessage").body(Map.of("chat_id", chatId, "text", reponse)).retrieve().toBodilessEntity();
        } catch (RuntimeException e) {
            log.warn("Réponse non envoyée ({})", e.getClass().getSimpleName());
        }
    }

    private static void pause() {
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
