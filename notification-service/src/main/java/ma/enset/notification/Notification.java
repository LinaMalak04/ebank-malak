package ma.enset.notification;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.Instant;

@Entity
public class Notification {
    /** Identifiant de l'événement Kafka : la clé primaire interdit donc les doublons. */
    @Id
    private String id;
    private String reference;
    @JsonIgnore
    @Column(nullable = false)
    private String clientId;
    @Column(length = 500)
    private String message;
    private Instant date;

    protected Notification() {
    }

    public Notification(String id, String reference, String clientId, String message, Instant date) {
        this.id = id;
        this.reference = reference;
        this.clientId = clientId;
        this.message = message;
        this.date = date;
    }

    public String getId() { return id; }
    public String getReference() { return reference; }
    public String getClientId() { return clientId; }
    public String getMessage() { return message; }
    public Instant getDate() { return date; }
}
