package ma.enset.notification;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class NotificationController {
    private final NotificationRepository notifications;

    public NotificationController(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    /** Uniquement les notifications du client connecté. */
    @GetMapping("/api/notifications")
    public List<Notification> mesNotifications(JwtAuthenticationToken auth) {
        return notifications.findByClientIdOrderByDateDesc(auth.getToken().getSubject());
    }
}
