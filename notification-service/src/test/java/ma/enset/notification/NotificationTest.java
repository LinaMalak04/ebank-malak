package ma.enset.notification;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(topics = "credit-events", partitions = 1)
class NotificationTest {
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired NotificationRepository notifications;
    @Autowired MockMvc mvc;

    static RequestPostProcessor utilisateur(String nom, String role) {
        return jwt().jwt(j -> j.subject("id-" + nom).claim("realm_access", Map.of("roles", List.of(role))))
                .authorities(new RolesKeycloak());
    }

    void envoyer(String id, String type) throws Exception {
        kafka.send("credit-events", "CR-1", """
                {"eventId":"%s","type":"%s","reference":"CR-1","clientId":"id-alice","montant":5000,
                 "statut":"ACCEPTEE","motif":"ok","dateDecision":"2026-12-27T12:00:00Z"}""".formatted(id, type)).get();
    }

    @Test
    void unSeulMessageParEvenementEtChacunSesNotifications() throws Exception {
        envoyer("e0", "DEMANDE_CREEE");
        kafka.send("credit-events", "CR-1", "pas du json").get();
        envoyer("e1", "DEMANDE_TRAITEE");
        envoyer("e1", "DEMANDE_TRAITEE");
        envoyer("fin", "DEMANDE_TRAITEE");
        // Une seule partition : quand "fin" est là, tout ce qui précède a été traité
        long limite = System.currentTimeMillis() + 20_000;
        while (!notifications.existsById("fin") && System.currentTimeMillis() < limite) Thread.sleep(100);

        assertThat(notifications.findAll()).extracting(Notification::getId).containsExactlyInAnyOrder("e1", "fin");
        mvc.perform(get("/api/notifications").with(utilisateur("alice", "CLIENT"))).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/notifications").with(utilisateur("bob", "CLIENT"))).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/notifications").with(utilisateur("sara", "CONSEILLER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }
}
