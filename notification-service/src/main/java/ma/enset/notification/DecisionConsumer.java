package ma.enset.notification;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.stereotype.Component;
import org.springframework.util.backoff.FixedBackOff;

import java.time.Instant;

@Component
public class DecisionConsumer {
    private static final Logger log = LoggerFactory.getLogger(DecisionConsumer.class);

    private final NotificationRepository notifications;
    private final ObjectMapper json;

    public DecisionConsumer(NotificationRepository notifications, ObjectMapper json) {
        this.notifications = notifications;
        this.json = json;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CreditEvent(String eventId, String type, String reference, String clientId,
                       String statut, String motif, Instant dateDecision) {
    }

    @KafkaListener(topics = "${app.kafka.topic}")
    public void recevoir(String message) throws JsonProcessingException {
        CreditEvent e = json.readValue(message, CreditEvent.class);
        if (!"DEMANDE_TRAITEE".equals(e.type())) {
            return;
        }
        if (notifications.existsById(e.eventId())) {
            log.info("Événement {} déjà traité, ignoré", e.eventId());
            return;
        }
        String decision = "ACCEPTEE".equals(e.statut()) ? "acceptée" : "refusée";
        notifications.save(new Notification(e.eventId(), e.reference(), e.clientId(),
                "Votre demande " + e.reference() + " a été " + decision + ". Motif : " + e.motif(), e.dateDecision()));
        log.info("Notification créée pour {} (événement {})", e.reference(), e.eventId());
    }

    @Configuration
    static class ErreursKafka {
        /** Panne passagère (base indisponible...) : on réessaie sans perdre l'événement. JSON illisible : on l'écarte. */
        @Bean
        DefaultErrorHandler errorHandler() {
            var handler = new DefaultErrorHandler(new FixedBackOff(2000, FixedBackOff.UNLIMITED_ATTEMPTS));
            handler.addNotRetryableExceptions(JsonProcessingException.class);
            return handler;
        }
    }
}
