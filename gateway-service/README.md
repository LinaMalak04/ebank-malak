# gateway-service

Point d'entrée unique de l'application (port 9999). Il exige un jeton Keycloak valide, puis transmet la requête au bon service.

| Chemin | Service |
|---|---|
| `/api/credits/**`, `/api/telegram/**` | `credit-service` |
| `/api/notifications/**` | `notification-service` |
| `/api/customers/**` | `customer-service` |
| `/api/accounts/**` | `ebank-service` |

- Requête sans jeton valide : **401**.
- CORS limité à `http://localhost:4200`.
- Les rôles sont vérifiés ensuite par chaque microservice.

## Lancement

Depuis la racine du projet, après `.\mvnw.cmd package` :

```powershell
java -jar gateway-service\target\gateway-service-1.0.0.jar
```

[Retour au README principal](../README.md)
