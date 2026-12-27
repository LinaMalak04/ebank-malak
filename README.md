<div align="center">

# E-Bank : demandes de crédit

**Un parcours de crédit complet et sécurisé, depuis Angular ou depuis Telegram via MCP.**

ENSET Mohammedia · Université Hassan II de Casablanca · Filière BDCC3

![Java 21](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![Angular 20](https://img.shields.io/badge/Angular-20-DD0031?logo=angular&logoColor=white)
![Apache Kafka 3.9](https://img.shields.io/badge/Apache%20Kafka-3.9-231F20?logo=apachekafka&logoColor=white)
![Keycloak 19](https://img.shields.io/badge/Keycloak-19-4D4D4D?logo=keycloak&logoColor=white)
![Telegram via MCP](https://img.shields.io/badge/Telegram-via%20MCP-26A5E4?logo=telegram&logoColor=white)

**Présenté par :** Lina Malak BEZZOUR · Amine EDARKAOUI · Majda AIT LAMOUDEN · Solayman OUMOUOU

**Encadrant :** Pr. Mohamed YOUSSFI

</div>

---

## Sommaire

- [Présentation](#présentation)
- [Architecture](#architecture)
- [Aperçu de l'application](#aperçu-de-lapplication)
- [Technologies](#technologies)
- [Les services](#les-services)
- [Sécurité](#sécurité)
- [Événements Kafka](#événements-kafka)
- [API](#api)
- [Lancement](#lancement)
- [Scénarios de démonstration](#scénarios-de-démonstration)
- [Tests](#tests)
- [Limites et perspectives](#limites-et-perspectives)

## Présentation

Un client dépose une demande de crédit depuis l'application web ou depuis un chatbot Telegram. Un conseiller l'accepte ou la refuse avec un motif, puis le client reçoit une notification.

### Points forts

- **Services E-Bank d'origine intégrés :** clients et comptes, avec les mêmes règles de sécurité.
- **Un seul microservice de crédit** pour les deux canaux : mêmes règles, mêmes statistiques.
- **Dépôt depuis Telegram via MCP**, après une confirmation explicite.
- **Compte Telegram associé** avec un code temporaire, sans mot de passe dans le chat.
- **Événements Kafka** pour chaque dépôt et chaque décision.
- **Notifications sans doublon**, même après l'arrêt du service.
- **Droits vérifiés côté serveur** avec Keycloak et OAuth 2.0.
- **Extension choisie :** suivi des demandes depuis Telegram avec `/demandes` et `/statut`.

## Architecture

<div align="center">
  <img src="docs/architecture.png" alt="Architecture de l'application" width="900" />
</div>

| Composant | Port | Rôle |
|---|---:|---|
| [`frontend`](frontend/README.md) | `4200` | Espace client et espace conseiller |
| [`gateway-service`](gateway-service/README.md) | `9999` | Point d'entrée unique, vérification du jeton |
| [`discovery-service`](discovery-service/README.md) | `8761` | Annuaire Eureka |
| [`customer-service`](customer-service/README.md) | `8084` | Clients de la banque |
| [`ebank-service`](ebank-service/README.md) | `8085` | Comptes, opérations et virements |
| [`credit-service`](credit-service/README.md) | `8081` | Demandes, décisions, statistiques, association Telegram |
| [`notification-service`](notification-service/README.md) | `8082` | Notifications créées à partir des décisions |
| [`mcp-server`](mcp-server/README.md) | `8083` | Outils MCP utilisés par le chatbot |
| [`telegram-bot`](telegram-bot/README.md) | – | Dialogue avec le client |
| [Keycloak](keycloak/README.md) | `8180` | Comptes, connexion et rôles |
| [Apache Kafka](docs/KAFKA.md) | `9092` | Topic `credit-events` |

### Parcours d'une demande

1. Le client se connecte avec Keycloak et dépose sa demande dans Angular, ou la confirme dans Telegram.
2. La Gateway vérifie le jeton et transmet la requête à `credit-service`.
3. `credit-service` vérifie le rôle, valide la demande et l'enregistre.
4. L'événement `DEMANDE_CREEE` est publié dans Kafka.
5. Le conseiller accepte ou refuse la demande avec un motif.
6. L'événement `DEMANDE_TRAITEE` est publié, puis `notification-service` crée la notification du client.

<details>
<summary><strong>Voir les diagrammes UML</strong></summary>

#### Cas d'utilisation

<img src="docs/diagrammes/cas-utilisation.svg" alt="Cas d'utilisation" width="800" />

#### Classes

<img src="docs/diagrammes/classes.svg" alt="Classes" width="800" />

#### États d'une demande

<img src="docs/diagrammes/etats.svg" alt="États d'une demande" width="800" />

#### Séquence : dépôt depuis Angular

<img src="docs/diagrammes/sequence-depot-angular.svg" alt="Séquence : dépôt depuis Angular" width="800" />

#### Séquence : association du compte Telegram

<img src="docs/diagrammes/sequence-association-telegram.svg" alt="Séquence : association du compte Telegram" width="800" />

#### Séquence : dépôt depuis Telegram via MCP

<img src="docs/diagrammes/sequence-depot-telegram-mcp.svg" alt="Séquence : dépôt depuis Telegram via MCP" width="800" />

#### Séquence : décision et notification

<img src="docs/diagrammes/sequence-decision-notification.svg" alt="Séquence : décision et notification" width="800" />

</details>

## Aperçu de l'application

### Espace client

<div align="center">
  <img src="docs/captures/19-espace-client-comptes.png" alt="Espace client avec les demandes et les notifications" width="850" />
</div>

<details>
<summary><strong>Voir le parcours complet du client</strong></summary>

Ces captures ont été prises avant l'ajout de la section « Mes comptes ».

**1. Connexion avec Keycloak**

<img src="docs/captures/01-connexion-keycloak.png" alt="1. Connexion avec Keycloak" width="800" />

**2. Saisie de la demande**

<img src="docs/captures/11-formulaire.png" alt="2. Saisie de la demande" width="800" />

**3. Récapitulatif avant confirmation**

<img src="docs/captures/02-confirmation-angular.png" alt="3. Récapitulatif avant confirmation" width="800" />

**4. Référence de la demande et code Telegram**

<img src="docs/captures/03-depot-angular-et-code-telegram.png" alt="4. Référence de la demande et code Telegram" width="800" />

**5. Demandes des deux canaux**

<img src="docs/captures/04-espace-client-deux-canaux.png" alt="5. Demandes des deux canaux" width="800" />

</details>

### Espace conseiller

<div align="center">
  <img src="docs/captures/20-tableau-de-bord-comptes.png" alt="Tableau de bord du conseiller" width="850" />
</div>

<details>
<summary><strong>Voir le travail du conseiller</strong></summary>

Ces captures ont été prises avant l'ajout de la section « Comptes des clients ».

**1. Demandes à traiter**

<img src="docs/captures/05-tableau-de-bord-avant.png" alt="1. Demandes à traiter" width="800" />

**2. Décision avec un motif**

<img src="docs/captures/06-decision-conseiller.png" alt="2. Décision avec un motif" width="800" />

**3. Compteurs mis à jour**

<img src="docs/captures/07-tableau-de-bord-apres.png" alt="3. Compteurs mis à jour" width="800" />

**4. Filtre par période**

<img src="docs/captures/08-filtre-periode.png" alt="4. Filtre par période" width="800" />

**5. Export des demandes en CSV**

<img src="docs/captures/21-export-csv.png" alt="5. Bouton Exporter en CSV" width="800" />

</details>

### Chatbot Telegram

Conversation enregistrée pendant les essais avec un **serveur Telegram simulé** ([fichier complet](docs/captures/conversation-telegram.txt)) :

```text
CLIENT | /credit
BOT    | Quel montant souhaitez-vous emprunter ? (de 1000 à 1000000 DH)
CLIENT | 30000
BOT    | Sur combien de mois ? (de 6 à 300)
CLIENT | 36
BOT    | Récapitulatif de votre demande :
       | - Montant : 30000 DH
       | - Durée : 36 mois
       | 
       | Répondez OUI pour confirmer ou NON pour abandonner.
CLIENT | OUI
BOT    | Demande enregistrée.
       | Référence : CR-2026-321738A9
       | Statut : En attente
```

<details>
<summary><strong>Voir le suivi des demandes (extension)</strong></summary>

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

</details>

## Technologies

| Domaine | Technologies |
|---|---|
| Services | Java 21, Spring Boot 3.5, Spring Data JPA |
| Routage et annuaire | Spring Cloud Gateway, Eureka |
| Appels entre services | OpenFeign, Resilience4J |
| Interface | Angular 20, keycloak-js |
| Sécurité | Keycloak 19, OpenID Connect, OAuth 2.0, Spring Security |
| Messagerie | Apache Kafka 3.9 |
| Chatbot | Spring AI (serveur et client MCP), Telegram Bot API |
| Données | H2, une base par microservice métier |
| Compilation | Maven Wrapper, npm |

## Les services

Chaque dossier possède son propre README avec ses détails.

### 1. Microservice de crédit

Il reçoit les demandes des deux canaux et applique les mêmes règles.

- Montant de 1 000 à 1 000 000 DH, durée de 6 à 300 mois.
- Référence unique pour chaque demande.
- Décision définitive, toujours accompagnée d'un motif.
- Compteurs et délai moyen de décision, avec filtre par période.

[Détails du service](credit-service/README.md)

### 2. Microservice de notifications

Il lit les décisions dans Kafka. L'identifiant de l'événement est la clé de la notification : un événement reçu deux fois ne crée donc pas de doublon.

[Détails du service](notification-service/README.md)

### 3. Serveur MCP et chatbot

| Outil MCP | Commande du bot | Effet |
|---|---|---|
| `associerCompte` | `/start CODE` | Relie la conversation au client |
| `deposerDemandeCredit` | `/credit` puis `OUI` | Dépose la demande |
| `suivreDemandes` | `/demandes`, `/statut` | Affiche toutes les demandes ou une seule, avec le statut |

[Détails du serveur MCP](mcp-server/README.md) · [Détails du chatbot](telegram-bot/README.md)

### 4. Clients et comptes (E-Bank d'origine)

`ebank-service` demande la fiche du client à `customer-service` avec OpenFeign, en transmettant le jeton de l'utilisateur. Un circuit breaker évite de bloquer l'application si `customer-service` est arrêté.

- Le client voit seulement ses comptes.
- Le conseiller voit tous les clients et tous les comptes.
- Ces données de démonstration sont recréées à chaque démarrage.

[Détails des clients](customer-service/README.md) · [Détails des comptes](ebank-service/README.md)

### 5. Gateway et annuaire

La Gateway trouve l'adresse des services dans Eureka.

<details>
<summary><strong>Voir l'annuaire Eureka</strong></summary>

**Services enregistrés**

<img src="docs/captures/15-eureka.png" alt="Services enregistrés" width="800" />

</details>

## Sécurité

- **Connexion :** Keycloak, avec le flux Authorization Code et PKCE.
- **Contrôle :** chaque microservice vérifie le jeton et le rôle.
- **Confidentialité :** un client ne peut consulter que ses propres demandes.

| Action | Client | Conseiller | Bot |
|---|:---:|:---:|:---:|
| Déposer depuis Angular | ✅ | ❌ | ❌ |
| Consulter une demande | Les siennes | Toutes | ❌ |
| Accepter ou refuser | ❌ | ✅ | ❌ |
| Tableau de bord | ❌ | ✅ | ❌ |
| Consulter les comptes | Les siens | Tous | ❌ |
| Gérer les clients, débiter, créditer, virer | ❌ | ✅ | ❌ |
| Consulter ses notifications | ✅ | ❌ | ❌ |
| Associer, déposer et suivre via MCP | ❌ | ❌ | ✅ |

<details>
<summary><strong>Voir les captures de sécurité</strong></summary>

**Un autre client ne voit aucune de ces demandes**

<img src="docs/captures/14-espace-client2.png" alt="Un autre client ne voit aucune de ces demandes" width="800" />

**Rôles dans Keycloak**

<img src="docs/captures/16-keycloak-roles.png" alt="Rôles dans Keycloak" width="800" />

**Applications dans Keycloak**

<img src="docs/captures/17-keycloak-clients.png" alt="Applications dans Keycloak" width="800" />

**Comptes de démonstration**

<img src="docs/captures/18-keycloak-utilisateurs.png" alt="Comptes de démonstration" width="800" />

</details>

## Événements Kafka

- Topic `credit-events`, 3 partitions, créé par `credit-service` à son démarrage : démarrer Kafka avant lui.
- Clé du message : référence de la demande, ce qui garde ses événements dans l'ordre.
- Publication après l'enregistrement en base (`AFTER_COMMIT`), avec `acks=all`.
- Groupe de consommation : `notification-service`, `auto-offset-reset=earliest`.
- Adresse du broker modifiable avec la variable `KAFKA_SERVERS`.

Démarrage de Kafka : [docs/KAFKA.md](docs/KAFKA.md). Format des messages et liste des API : [docs/contrats.md](docs/contrats.md).

[Exemples d'événements lus pendant les essais](docs/captures/evenements-kafka.txt)

## API

Toutes les requêtes passent par `http://localhost:9999` avec un jeton Keycloak.

| Méthode | Chemin | Rôle |
|---|---|---|
| `POST` | `/api/credits` | Client |
| `GET` | `/api/credits/mes-demandes` | Client |
| `GET` | `/api/credits/{reference}` | Client propriétaire, conseiller |
| `GET` | `/api/credits?du=&au=` | Conseiller |
| `GET` | `/api/credits/stats?du=&au=` | Conseiller |
| `PUT` | `/api/credits/{reference}/decision` | Conseiller |
| `GET` | `/api/notifications` | Client |
| `GET` | `/api/customers/moi` | Client |
| `GET` | `/api/accounts/mes-comptes` | Client |
| `GET` | `/api/accounts/{accountId}/operations` | Client propriétaire, conseiller |
| tous | `/api/customers`, `/api/accounts` | Conseiller |
| `POST` | `/api/telegram/code` | Client |
| `POST` | `/api/telegram/associations` | Bot |
| `POST` | `/api/telegram/credits` | Bot |
| `GET` | `/api/telegram/credits?chatId=` | Bot |

<details>
<summary><strong>Voir les réponses de l'API selon l'utilisateur</strong></summary>

```text
[client2] GET /api/credits/CR-2026-C313746B -> 403
[client2] GET /api/credits/stats -> 403
[client2] PUT /api/credits/CR-2026-C313746B/decision -> 403
[sans jeton] GET /api/credits/stats -> 401
[conseiller1] GET /api/credits/stats -> 200 {"enAttente":1,"acceptees":1,"refusees":1,"delaiMoyenSecondes":2.0}
[conseiller1] PUT /api/credits/CR-2026-C313746B/decision -> 409 {"type":"about:blank","title":"Conflict","status":409,"detail":"La demande CR-2026-C313746B a déjà été traitée","instance":"/api/credits/CR-2026-C313746B/decision"}
```

</details>

## Lancement

Prérequis : Java 21, Node 22 et Docker Desktop.

### Lancement rapide

Placer le projet dans un dossier au chemin court, par exemple `C:\ebank`, et ouvrir Docker Desktop. Puis, depuis la racine du projet :

```powershell
powershell -ExecutionPolicy Bypass -File demarrer.ps1
```

Ce script lance Kafka et Keycloak dans Docker, compile si nécessaire, puis démarre les services et Angular. Le premier lancement prend plusieurs minutes. Les journaux sont dans le dossier `logs`. Pour tout arrêter :

```powershell
powershell -ExecutionPolicy Bypass -File arreter.ps1
```

Le bot se lance à part (étape 4 ci-dessous).

### Lancement étape par étape

**1. Kafka et Keycloak** : avec Docker Desktop, une seule commande depuis la racine du projet suffit :

```powershell
docker compose up -d
```

Kafka écoute sur `localhost:9092` et Keycloak sur `localhost:8180`, avec le realm déjà importé. Au premier lancement, attendre que http://localhost:8180 réponde (environ 2 minutes) avant de démarrer les services. Pour tout arrêter : `docker compose down`.

<details>
<summary><strong>Sans Docker</strong></summary>

- **Kafka 3.9** : suivre [docs/KAFKA.md](docs/KAFKA.md).
- **Keycloak 19** (avec Java 17) : suivre [keycloak/README.md](keycloak/README.md).

</details>

**2. Compiler et tester** les services :

```powershell
.\mvnw.cmd package
```

**3. Démarrer les services**, chacun dans un terminal, dans cet ordre :

```powershell
java -jar discovery-service\target\discovery-service-1.0.0.jar
java -jar customer-service\target\customer-service-1.0.0.jar
java -jar ebank-service\target\ebank-service-1.0.0.jar
java -jar credit-service\target\credit-service-1.0.0.jar
java -jar notification-service\target\notification-service-1.0.0.jar
java -jar gateway-service\target\gateway-service-1.0.0.jar
java -jar mcp-server\target\mcp-server-1.0.0.jar
```

**4. Bot Telegram** : créer un bot avec @BotFather, puis coller son token quand le script le demande (il ne s'affiche pas) :

```powershell
powershell -ExecutionPolicy Bypass -File telegram-bot\demarrer.ps1
```

**5. Angular** :

```powershell
cd frontend
npm install
npm start
```

Ouvrir http://localhost:4200. Après le démarrage, Eureka peut demander une trentaine de secondes avant que la Gateway trouve tous les services.

### Comptes de démonstration

| Utilisateur | Mot de passe | Rôle |
|---|---|---|
| `client1` | `demo1234` | CLIENT |
| `client2` | `demo1234` | CLIENT |
| `conseiller1` | `demo1234` | CONSEILLER |

Données fictives, à ne pas utiliser hors démonstration. Le secret du client `ebank-mcp` fourni dans le realm est lui aussi une valeur de démonstration (variable `MCP_CLIENT_SECRET`).

## Scénarios de démonstration

| # | Scénario | Résultat attendu |
|---|---|---|
| 1 | `client1` dépose une demande dans Angular | Référence affichée, statut « En attente » |
| 2 | `client1` clique sur « Associer Telegram » et envoie `/start CODE` au bot | Compte associé |
| 3 | `/credit`, montant, durée, puis `/annuler` | Aucune demande créée |
| 4 | `/credit`, montant, durée, puis `OUI` | Référence renvoyée, demande visible dans Angular |
| 5 | `conseiller1` se connecte | Les deux demandes sont visibles |
| 6 | Arrêter `notification-service`, accepter la demande Telegram, le redémarrer | Tableau de bord à jour, notification reçue |
| 7 | Republier le même événement dans Kafka | Toujours une seule notification |
| 8 | `client2` appelle l'API de cette demande, du tableau de bord ou de la décision | 403 |
| 9 | `/demandes` dans Telegram (extension) | Statuts à jour |
| 10 | Arrêter `credit-service`, puis déposer depuis Telegram | Message d'indisponibilité |

<details>
<summary><strong>Voir le message affiché pendant une panne</strong></summary>

**Service crédit arrêté**

<img src="docs/captures/10-service-indisponible.png" alt="Service crédit arrêté" width="800" />

</details>

## Tests

```powershell
.\mvnw.cmd package
```

| Service | Tests | Points vérifiés |
|---|---:|---|
| `credit-service` | 8 | Dépôt, décision unique, droits, association Telegram, statistiques, événements |
| `notification-service` | 1 | Absence de doublon et confidentialité |
| `customer-service` | 2 | Fiche du client connecté, accès du conseiller |
| `ebank-service` | 3 | Comptes du client, opérations réservées au conseiller, panne |
| `telegram-bot` | 6 | Confirmation, interruption, saisies invalides, conversations séparées, suivi d'une demande, panne |

Les scénarios ont aussi été exécutés de bout en bout avec Kafka et Keycloak dans Docker et un navigateur réel : 31 vérifications réussies. Seule l'API Telegram était simulée : la connexion aux serveurs de Telegram reste à valider avec un token.

## Limites et perspectives

- Si Kafka est arrêté au moment d'un dépôt ou d'une décision, l'opération est enregistrée mais son événement est perdu (erreur journalisée).
- Le serveur MCP fait confiance au bot : il n'écoute que sur `127.0.0.1`.
- Les saisies en cours dans le bot sont gardées en mémoire : un redémarrage les efface, sans créer de demande.
- Pistes d'amélioration : modèle Transactional Outbox, PostgreSQL, images Docker des services et notifications en temps réel.
