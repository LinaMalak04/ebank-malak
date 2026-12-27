# telegram-bot

Chatbot Telegram et client MCP. Il suit des étapes fixes, sans modèle de langage.

| Commande | Effet |
|---|---|
| `/start CODE` | Associe la conversation au compte E-Bank |
| `/credit` | Démarre une demande |
| `/demandes` | Affiche les demandes et leur statut (extension) |
| `/statut REFERENCE` | Affiche une seule demande du client |
| `/annuler` | Abandonne la saisie |

Rien n'est déposé avant la réponse `OUI`. Le code d'association se génère dans l'espace client :

![Code d'association](../docs/captures/03-depot-angular-et-code-telegram.png)

## Suivi des demandes

Extrait enregistré avec un serveur Telegram simulé :

```text
CLIENT | /demandes
BOT    | Vos dernières demandes :
       | 
       | CR-2026-321738A9
       | 30000.00 DH sur 36 mois
       | Statut : Acceptée
       | Motif : Dossier solide
       | 
       | CR-2026-C996F1D1
       | 50000.00 DH sur 24 mois
       | Statut : En attente
```

## Lancement

Créer un bot avec @BotFather, puis, depuis la racine du projet :

```powershell
powershell -ExecutionPolicy Bypass -File telegram-bot\demarrer.ps1
```

Le script demande le token sans l'afficher ni l'enregistrer. Le token ne doit jamais être écrit dans le code ni envoyé sur GitHub.

Tests : `.\mvnw.cmd -pl telegram-bot test` (6 tests).

[Retour au README principal](../README.md)
