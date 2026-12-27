# notification-service

Consomme le topic `credit-events` et crée une notification pour chaque décision (port 8082).

- **Pas de doublon :** `eventId` est la clé de la notification.
- **Reprise après arrêt :** le groupe `notification-service` garde sa position dans Kafka.
- **Message illisible :** il est écarté pour ne pas bloquer les suivants.
- `GET /api/notifications` renvoie seulement les notifications du client connecté.

![Notifications du client](../docs/captures/13-notification-refus.png)

## Lancement

Depuis la racine du projet, après `.\mvnw.cmd package` :

```powershell
java -jar notification-service\target\notification-service-1.0.0.jar
```

Tests : `.\mvnw.cmd -pl notification-service test` (1 test).

[Retour au README principal](../README.md)
