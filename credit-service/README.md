# credit-service

Cœur du projet (port 8081). Il reçoit les demandes d'Angular et de Telegram et leur applique les mêmes règles.

| Méthode | Chemin | Rôle |
|---|---|---|
| POST | `/api/credits` | CLIENT |
| GET | `/api/credits/mes-demandes` | CLIENT |
| GET | `/api/credits/{reference}` | CLIENT propriétaire, CONSEILLER |
| GET | `/api/credits`, `/api/credits/stats` | CONSEILLER |
| PUT | `/api/credits/{reference}/decision` | CONSEILLER |
| POST | `/api/telegram/code` | CLIENT |
| POST, GET | `/api/telegram/associations`, `/api/telegram/credits` | BOT |

## Règles

- Montant de 1 000 à 1 000 000 DH, durée de 6 à 300 mois.
- Une décision exige un motif et devient définitive (sinon **409**).
- Le code Telegram est valable 10 minutes et ne sert qu'une fois.
- L'événement Kafka part seulement après l'enregistrement en base.

## Captures

![Décision du conseiller](../docs/captures/06-decision-conseiller.png)

![Compteurs](../docs/captures/12-tableau-de-bord-refus.png)

## Lancement

Depuis la racine du projet, après `.\mvnw.cmd package` :

```powershell
java -jar credit-service\target\credit-service-1.0.0.jar
```

Tests : `.\mvnw.cmd -pl credit-service test` (8 tests).

[Retour au README principal](../README.md)
