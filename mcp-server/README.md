# mcp-server

Serveur **MCP** (port 8083, chemin `/mcp`) qui relie le bot Telegram au microservice de crédit, à travers la Gateway.

| Outil | Paramètres | Effet |
|---|---|---|
| `associerCompte` | `code`, `chatId` | Relie la conversation au client |
| `deposerDemandeCredit` | `chatId`, `montant`, `dureeMois` | Dépose la demande |
| `suivreDemandes` | `chatId` | Renvoie les demandes et leur statut |

Aucun outil n'accepte d'identifiant client : c'est `credit-service` qui retrouve le client associé à la conversation.

Le serveur obtient son propre jeton Keycloak (client `ebank-mcp`, rôle `BOT`). Il n'écoute que sur `127.0.0.1`. Le secret se change avec la variable `MCP_CLIENT_SECRET`.

## Lancement

Depuis la racine du projet, après `.\mvnw.cmd package` :

```powershell
java -jar mcp-server\target\mcp-server-1.0.0.jar
```

[Retour au README principal](../README.md)
