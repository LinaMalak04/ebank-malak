# ebank-service

Comptes bancaires et opérations (port 8085). Ce service vient du projet E-Bank d'origine. Il demande les clients à `customer-service` avec **OpenFeign** et un circuit breaker **Resilience4J**.

| Méthode | Chemin par la Gateway | Rôle |
|---|---|---|
| GET | `/api/accounts/mes-comptes` | CLIENT |
| GET | `/api/accounts/{accountId}/operations` | CLIENT propriétaire, CONSEILLER |
| GET, POST | `/api/accounts` | CONSEILLER |
| POST | `/api/accounts/{accountId}/debit`, `/credit` | CONSEILLER |
| POST | `/api/accounts/transfer` | CONSEILLER |

Si `customer-service` est arrêté, le client reçoit une erreur 503 sur ses comptes, mais la demande de crédit reste utilisable.

![Comptes du client](../docs/captures/19-espace-client-comptes.png)

## Lancement

Depuis la racine du projet, après `.\mvnw.cmd package` :

```powershell
java -jar ebank-service\target\ebank-service-1.0.0.jar
```

Tests : `.\mvnw.cmd -pl ebank-service test` (3 tests).

[Retour au README principal](../README.md)
