# customer-service

Clients de la banque (port 8084). Ce service vient du projet E-Bank d'origine. La sécurité Keycloak et la fiche du client connecté ont été ajoutées.

| Méthode | Chemin par la Gateway | Rôle |
|---|---|---|
| GET | `/api/customers/moi` | CLIENT |
| GET, POST | `/api/customers` | CONSEILLER |
| GET, PUT | `/api/customers/{id}` | CONSEILLER |
| GET | `/api/customers/search?keyword=` | CONSEILLER |

Le champ `username` relie une fiche au compte Keycloak du client. Les données sont recréées à chaque démarrage.

## Lancement

Depuis la racine du projet, après `.\mvnw.cmd package` :

```powershell
java -jar customer-service\target\customer-service-1.0.0.jar
```

Tests : `.\mvnw.cmd -pl customer-service test` (2 tests).

[Retour au README principal](../README.md)
