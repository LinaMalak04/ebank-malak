# frontend

Application **Angular 20** (port 4200) avec un espace client et un espace conseiller. La connexion passe par Keycloak et tous les appels passent par la Gateway.

| Saisie | Confirmation |
|---|---|
| ![Formulaire](../docs/captures/11-formulaire.png) | ![Confirmation](../docs/captures/02-confirmation-angular.png) |

| Demandes et notifications | Tableau de bord |
|---|---|
| ![Espace client](../docs/captures/13-notification-refus.png) | ![Tableau de bord](../docs/captures/12-tableau-de-bord-refus.png) |

Le conseiller peut exporter les demandes affichées en CSV, avec le bouton « Exporter en CSV ».

![Export CSV](../docs/captures/21-export-csv.png)

## Fichiers principaux

| Fichier | Rôle |
|---|---|
| `src/app/auth.ts` | Connexion Keycloak et ajout du jeton |
| `src/app/api.ts` | Appels à l'API |
| `src/app/client.ts` | Espace client |
| `src/app/conseiller.ts` | Tableau de bord |

## Lancement

```powershell
npm install
npm start
```

[Retour au README principal](../README.md)
