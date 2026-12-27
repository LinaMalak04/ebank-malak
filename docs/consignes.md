# E-Bank : les quatre parties du projet

| Partie | Membre | Dossiers |
|---|---|---|
| 1. Socle, crédit, clients et comptes | **Lina** | `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn`, `discovery-service`, `credit-service`, `customer-service`, `ebank-service` |
| 2. Sécurité, Docker, Kafka et notifications | **Amine** | `keycloak`, `docker-compose.yml`, `kafka`, `demarrer.ps1`, `arreter.ps1`, `gateway-service`, `notification-service` |
| 3. Application Angular | **Majda** | `frontend` |
| 4. Telegram et MCP | **Solayman** | `mcp-server`, `telegram-bot` |

Les noms des API, des rôles et des événements sont dans `docs/contrats.md`. Tout le monde doit utiliser les mêmes, sinon les parties ne marcheront pas ensemble.

---

## Partie 1. Lina : socle, crédit, clients et comptes

**Le socle**
1. Créer le projet Maven parent (Java 21, Spring Boot, Spring Cloud).
2. Créer l'annuaire Eureka (`discovery-service`, port 8761).

**Le microservice de crédit** (`credit-service`, port 8081)
1. Créer l'entité `DemandeCredit` : référence unique, client, montant, durée, canal, statut, motif, dates.
2. Déposer une demande, avec contrôle du montant (1 000 à 1 000 000 DH) et de la durée (6 à 300 mois).
3. Accepter ou refuser avec un motif obligatoire. Une demande traitée ne change plus.
4. Calculer les statistiques : en attente, acceptées, refusées, délai moyen, avec un filtre par période.
5. Générer le code d'association Telegram : valable 10 minutes, une seule utilisation.
6. Publier un événement dans Kafka après chaque dépôt et chaque décision.
7. Vérifier les droits : un client ne voit que ses demandes.

**Les services clients et comptes** (`customer-service` 8084, `ebank-service` 8085)
1. Reprendre les deux services de l'E-Bank d'origine et les protéger avec Keycloak.
2. Relier les comptes aux clients avec OpenFeign, et prévoir le cas d'une panne.

**C'est bon si :** les tests des trois services passent, et une deuxième décision sur la même demande renvoie une erreur 409.

---

## Partie 2. Amine : sécurité, Docker, Kafka et notifications

**Keycloak**
1. Créer le realm `ebank-realm` avec les rôles `CLIENT`, `CONSEILLER` et `BOT`.
2. Créer les applications `ebank-angular` (publique, PKCE) et `ebank-mcp` (confidentielle).
3. Créer les comptes fictifs `client1`, `client2` et `conseiller1`, puis exporter le realm. **À partager en premier : les autres en ont besoin.**

**Docker et Kafka**
1. Écrire `docker-compose.yml` pour lancer Kafka (9092) et Keycloak (8180), avec le realm importé automatiquement.
2. Écrire le guide Kafka et les scripts `demarrer.ps1` et `arreter.ps1`.

**La Gateway** (`gateway-service`, port 9999)
1. Créer les routes vers les services avec Eureka.
2. Vérifier le jeton Keycloak avant de transmettre une requête.
3. Autoriser seulement l'application Angular (CORS).

**Le microservice de notifications** (`notification-service`, port 8082)
1. Lire les événements du topic `credit-events` et garder seulement les décisions.
2. Enregistrer une notification par décision, sans doublon, dans sa propre base.
3. Créer l'API qui renvoie au client ses notifications.

**C'est bon si :** une requête sans jeton renvoie 401, le même événement reçu deux fois donne une seule notification, et une décision prise pendant l'arrêt du service est traitée au redémarrage.

---

## Partie 3. Majda : application Angular

**La base** (`frontend`, port 4200)
1. Créer l'application Angular et la connexion avec Keycloak.
2. Envoyer le jeton à chaque appel, seulement vers la Gateway.
3. Protéger les pages selon le rôle.

**L'espace client**
1. Formulaire de demande : montant, durée, récapitulatif, confirmation, puis référence.
2. Liste des demandes avec leur statut et le motif.
3. Notifications du client.
4. Bouton « Associer Telegram » qui affiche le code.
5. Section « Mes comptes ».

**L'espace conseiller**
1. Liste de toutes les demandes, avec le canal.
2. Accepter ou refuser avec un motif.
3. Tableau de bord : compteurs, délai moyen, filtre par période.
4. Comptes des clients et export en CSV.

**Les erreurs :** afficher un message clair si un service est arrêté.

**C'est bon si :** le parcours complet marche avec `client1` puis `conseiller1`, et un client ne peut pas ouvrir la page du conseiller.

*En attendant les API, commencer les écrans avec des données fictives.*

---

## Partie 4. Solayman : Telegram et MCP

**Le serveur MCP** (`mcp-server`, port 8083)
1. Créer le serveur avec Spring AI, accessible seulement depuis la machine.
2. Créer trois outils : associer un compte, déposer une demande, suivre ses demandes.
3. Obtenir un jeton Keycloak avec `ebank-mcp`, puis appeler le service crédit par la Gateway.

**Le bot** (`telegram-bot`)
1. Créer le bot avec @BotFather. Le token est lu au lancement, jamais écrit dans le code.
2. Associer le compte avec `/start CODE`.
3. Demander le crédit avec `/credit` : montant, durée, récapitulatif, puis attendre `OUI`.
4. Suivre les demandes avec `/demandes` et `/statut REFERENCE`.
5. Abandonner avec `/annuler`.
6. Afficher un message clair si le service crédit est arrêté.

**L'essai réel**
1. Tester toutes les commandes avec le vrai Telegram.
2. Faire les captures de la conversation, sans montrer le token.

**C'est bon si :** rien n'est enregistré avant `OUI`, et la demande déposée dans Telegram apparaît dans Angular avec le canal Telegram.

---

## Ordre conseillé

1. **Lina** pousse le `pom.xml` et les fichiers Maven, puis l'API crédit.
2. **Amine** pousse le realm Keycloak et `docker-compose.yml`.
3. **Majda** et **Solayman** branchent Angular et le bot sur l'API.
4. Tout le monde teste ensemble : dépôt depuis Angular et Telegram, décision, notification, tableau de bord.

## Règles pour GitHub

- Travailler sur la branche `travail-groupe`, avec son propre compte GitHub.
- Modifier seulement ses dossiers. Dans le `pom.xml`, ajouter uniquement le nom de ses services.
- Faire un commit à chaque étape qui marche, puis `git pull --rebase` et `git push`.
- Ne jamais envoyer le token Telegram ni un vrai mot de passe.

Pour récupérer le projet :

```powershell
git clone -c core.longpaths=true -b travail-groupe https://github.com/LinaMalak04/ebank-credit.git C:\ebank
```
