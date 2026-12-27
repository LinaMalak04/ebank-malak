# Contrats entre les services

Ne changez pas ces noms sans prévenir le groupe : les autres parties en dépendent.

## Keycloak

- Issuer : `http://localhost:8180/realms/ebank-realm`
- Rôles du realm : `CLIENT`, `CONSEILLER`, `BOT`
- Client `ebank-angular` : public, Authorization Code + PKCE, redirection `http://localhost:4200/*`, web origin `http://localhost:4200`
- Client `ebank-mcp` : confidentiel, service account activé avec le rôle `BOT`
- L'identité d'un client est le claim `sub` du jeton.

## API crédit (via la Gateway, `http://localhost:9999`)

| Méthode et chemin | Rôle | Corps ou paramètres |
|---|---|---|
| POST `/api/credits` | CLIENT | `{"montant": 50000, "dureeMois": 24}` |
| GET `/api/credits/mes-demandes` | CLIENT | |
| GET `/api/credits/{reference}` | CLIENT propriétaire, CONSEILLER | |
| GET `/api/credits` | CONSEILLER | `du`, `au` facultatifs (`AAAA-MM-JJ`, inclus) |
| GET `/api/credits/stats` | CONSEILLER | `du`, `au` facultatifs |
| PUT `/api/credits/{reference}/decision` | CONSEILLER | `{"decision": "ACCEPTEE", "motif": "..."}` |
| POST `/api/telegram/code` | CLIENT | renvoie `{"code", "expireLe"}`, valable 10 min, une seule fois |
| POST `/api/telegram/associations` | BOT | `{"code": "...", "chatId": 123}` |
| POST `/api/telegram/credits` | BOT | `{"chatId": 123, "montant": 50000, "dureeMois": 24}` |
| GET `/api/telegram/credits?chatId=123` | BOT | demandes du client associé |

Règles : montant de 1 000 à 1 000 000, durée de 6 à 300 mois, motif obligatoire.

Une demande contient : `reference`, `clientId`, `clientNom`, `montant`, `dureeMois`, `canal` (`ANGULAR`, `TELEGRAM`), `statut` (`EN_ATTENTE`, `ACCEPTEE`, `REFUSEE`), `motif`, `conseiller`, `dateDepot`, `dateDecision`.

Les statistiques contiennent : `enAttente`, `acceptees`, `refusees`, `delaiMoyenSecondes` (`null` si rien n'est traité).

Erreurs : 400 donnée invalide, 401 non connecté, 403 interdit, 404 introuvable, 409 déjà traitée. Pour les règles du service, le message à afficher est dans `detail`.

## API notifications

| Méthode et chemin | Rôle | Réponse |
|---|---|---|
| GET `/api/notifications` | CLIENT | ses notifications : `id`, `reference`, `message`, `date` |

## Événements Kafka

Topic `credit-events`, clé = référence, valeur = texte JSON :

```json
{
  "eventId": "9d0c4c1e-7a53-4a0e-9b57-0d1f6c1f2a11",
  "type": "DEMANDE_TRAITEE",
  "reference": "CR-2026-1A2B3C4D",
  "clientId": "claim sub du client",
  "montant": 50000,
  "dureeMois": 24,
  "canal": "TELEGRAM",
  "statut": "ACCEPTEE",
  "motif": "Dossier solide",
  "dateDepot": "2026-12-27T12:00:00Z",
  "dateDecision": "2026-12-27T12:30:00Z"
}
```

`type` vaut `DEMANDE_CREEE` ou `DEMANDE_TRAITEE`. Lire la valeur avec un `StringDeserializer`, puis Jackson.

## Clients et comptes (services E-Bank d'origine)

| Méthode | Chemin | Rôle |
|---|---|---|
| GET | `/api/customers/moi` | CLIENT |
| tous | `/api/customers`, `/api/customers/{id}` | CONSEILLER |
| GET | `/api/accounts/mes-comptes` | CLIENT |
| GET | `/api/accounts/{accountId}/operations` | CLIENT propriétaire, CONSEILLER |
| tous | `/api/accounts`, `/api/accounts/{accountId}/debit`, `/credit`, `/api/accounts/transfer` | CONSEILLER |

Ports : `customer-service` 8084, `ebank-service` 8085.
