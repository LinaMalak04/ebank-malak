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
- [Visite de l'application](#visite-de-lapplication)
- [Technologies](#technologies)
- [Organisation du projet](#organisation-du-projet)
- [Les services](#les-services)
- [Sécurité](#sécurité)
- [Événements Kafka](#événements-kafka)
- [API](#api)
- [Lancement](#lancement)
- [Scénarios de démonstration](#scénarios-de-démonstration)
- [Tests](#tests)
- [Limites et perspectives](#limites-et-perspectives)

## Présentation

E-Bank est une application bancaire en microservices. Ce projet lui ajoute un parcours complet de **demande de crédit**, du dépôt par le client jusqu'à la notification de la décision.

Le client choisit son canal : l'application web Angular ou un chatbot Telegram. Dans les deux cas, la demande arrive dans le même microservice, avec les mêmes contrôles. Un conseiller la consulte, l'accepte ou la refuse avec un motif. Le client est ensuite informé par une notification.

### Les utilisateurs

| Utilisateur | Ce qu'il peut faire |
|---|---|
| **Client** | Voir ses comptes, demander un crédit, suivre ses demandes, lire ses notifications, associer son compte Telegram |
| **Conseiller** | Voir toutes les demandes et tous les comptes, accepter ou refuser avec un motif, suivre les indicateurs, exporter les demandes |
| **Chatbot** | Déposer et suivre une demande au nom du client qui a associé son compte Telegram |

### Points forts

- **Un seul microservice de crédit** pour les deux canaux : mêmes règles, mêmes statistiques.
- **Dépôt depuis Telegram via MCP**, seulement après une confirmation explicite.
- **Compte Telegram associé** avec un code temporaire, sans mot de passe dans la conversation.
- **Événements Kafka** pour chaque dépôt et chaque décision.
- **Notifications sans doublon**, même après l'arrêt du service.
- **Droits vérifiés côté serveur** avec Keycloak et OAuth 2.0.
- **Services E-Bank d'origine intégrés :** clients et comptes, avec les mêmes règles de sécurité.
- **Extension choisie :** suivi des demandes depuis Telegram avec `/demandes` et `/statut`.
- **Lancement en une commande** avec Docker et un script.

## Architecture

<div align="center">
  <img src="docs/architecture.png" alt="Architecture de l'application" width="900" />
</div>

L'utilisateur passe par Angular ou par Telegram. Toutes les requêtes métier entrent par la **Gateway**, qui vérifie le jeton Keycloak puis trouve le bon service dans **Eureka**. Chaque microservice métier possède sa propre base de données.

Les services communiquent de deux façons :

- **En direct (HTTP)** quand une réponse est attendue tout de suite, par exemple pour déposer une demande.
- **Par événements (Kafka)** quand le traitement peut attendre, par exemple pour créer une notification. Une panne du service de notifications ne bloque donc pas le conseiller.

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
<summary><strong>Voir les sept diagrammes UML</strong></summary>

#### Cas d'utilisation

Les actions possibles pour le client et pour le conseiller. Toutes demandent une authentification.

<img src="docs/diagrammes/cas-utilisation.svg" alt="Cas d'utilisation" width="800" />

#### Classes

Les entités du service crédit, l'événement envoyé dans Kafka et la notification. Les deux services ne partagent aucune table.

<img src="docs/diagrammes/classes.svg" alt="Classes" width="800" />

#### États d'une demande

Une demande est en attente, puis acceptée ou refusée. Ces deux derniers états sont définitifs.

<img src="docs/diagrammes/etats.svg" alt="États d'une demande" width="800" />

#### Séquence : dépôt depuis Angular

L'identité du client vient du jeton, jamais du formulaire.

<img src="docs/diagrammes/sequence-depot-angular.svg" alt="Séquence : dépôt depuis Angular" width="800" />

#### Séquence : association du compte Telegram

Le client génère un code dans Angular, puis l'envoie au bot. Il n'écrit jamais son mot de passe dans Telegram.

<img src="docs/diagrammes/sequence-association-telegram.svg" alt="Séquence : association du compte Telegram" width="800" />

#### Séquence : dépôt depuis Telegram via MCP

Le bot appelle le serveur MCP uniquement après la réponse `OUI`.

<img src="docs/diagrammes/sequence-depot-telegram-mcp.svg" alt="Séquence : dépôt depuis Telegram via MCP" width="800" />

#### Séquence : décision et notification

Kafka conserve la décision, même si le service de notifications est arrêté.

<img src="docs/diagrammes/sequence-decision-notification.svg" alt="Séquence : décision et notification" width="800" />

</details>

## Visite de l'application

Toutes les captures viennent de l'application lancée avec Docker. Les noms et les montants sont fictifs.

### Espace client

#### 1. Connexion

L'utilisateur est redirigé vers la page de Keycloak. L'application ne reçoit et ne garde jamais son mot de passe.

<div align="center">
  <img src="docs/captures/01-connexion-keycloak.png" alt="Page de connexion Keycloak" width="850" />
</div>

#### 2. Accueil du client

Une seule page regroupe ses comptes, le formulaire de crédit, l'association Telegram, ses demandes et ses notifications.

<div align="center">
  <img src="docs/captures/13-notification-refus.png" alt="Espace client complet" width="850" />
</div>

#### 3. Demande de crédit

Le client saisit le montant et la durée. Le bouton « Continuer » reste inactif si une valeur est hors limites. Le serveur refait ensuite les mêmes contrôles.

<div align="center">
  <img src="docs/captures/11-formulaire.png" alt="Formulaire de demande de crédit" width="850" />
</div>

#### 4. Récapitulatif

Rien n'est envoyé avant le clic sur « Confirmer le dépôt ». Le client peut encore modifier sa demande.

<div align="center">
  <img src="docs/captures/02-confirmation-angular.png" alt="Récapitulatif avant confirmation" width="850" />
</div>

#### 5. Référence et code Telegram

La demande est enregistrée et sa référence s'affiche. Sur cette capture, le client a aussi demandé un code pour associer Telegram. Ce code est valable 10 minutes et ne sert qu'une fois.

<div align="center">
  <img src="docs/captures/03-depot-angular-et-code-telegram.png" alt="Référence de la demande et code Telegram" width="850" />
</div>

#### 6. Demandes des deux canaux

La demande déposée dans Telegram apparaît dans le même tableau que celle d'Angular. La colonne « Canal » indique son origine.

<div align="center">
  <img src="docs/captures/04-espace-client-deux-canaux.png" alt="Demandes des deux canaux" width="850" />
</div>

#### 7. Décision et notification

Après la décision du conseiller, le client voit le nouveau statut, le motif et une notification.

<div align="center">
  <img src="docs/captures/09-statut-et-notification.png" alt="Statut à jour et notification" width="850" />
</div>

### Espace conseiller

#### 1. Demandes à traiter

Le conseiller voit les demandes de tous les clients, les indicateurs et les comptes.

<div align="center">
  <img src="docs/captures/05-tableau-de-bord-avant.png" alt="Tableau de bord avant décision" width="850" />
</div>

#### 2. Décision avec un motif

Les boutons « Accepter » et « Refuser » restent inactifs tant que le motif est vide. Une décision ne peut plus être modifiée.

<div align="center">
  <img src="docs/captures/06-decision-conseiller.png" alt="Décision avec un motif" width="850" />
</div>

#### 3. Indicateurs après une acceptation

Les compteurs et le délai moyen de décision sont mis à jour aussitôt. Le délai est très court ici, car les captures viennent d'un essai automatique.

<div align="center">
  <img src="docs/captures/07-tableau-de-bord-apres.png" alt="Tableau de bord après une acceptation" width="850" />
</div>

#### 4. Indicateurs après un refus

Le motif du refus reste visible dans la liste.

<div align="center">
  <img src="docs/captures/12-tableau-de-bord-refus.png" alt="Tableau de bord après un refus" width="850" />
</div>

#### 5. Filtre par période

Les dates filtrent à la fois la liste et les indicateurs. Ici, aucune demande ne correspond.

<div align="center">
  <img src="docs/captures/08-filtre-periode.png" alt="Filtre par période" width="850" />
</div>

#### 6. Export en CSV

Le bouton « Exporter en CSV » télécharge les demandes affichées dans un fichier lisible par Excel.

<div align="center">
  <img src="docs/captures/21-export-csv.png" alt="Bouton Exporter en CSV" width="850" />
</div>

### Chatbot Telegram

Le bot suit des étapes fixes et n'utilise pas de modèle de langage. Les conversations suivantes ont été enregistrées avec un **serveur Telegram simulé** ([fichier complet](docs/captures/conversation-telegram.txt)).

#### 1. Association du compte

Le client envoie le code affiché dans Angular.

```text
CLIENT | /start L4BDT7YE
BOT    | Compte associé à client1.
       | 
       | Commandes disponibles :
       | /credit - déposer une demande de crédit
       | /demandes - suivre mes demandes
       | /statut REFERENCE - suivre une seule demande
       | /annuler - abandonner la saisie en cours
```

#### 2. Demande de crédit

Le bot demande le montant et la durée, puis attend `OUI`. Avant cette réponse, rien n'est enregistré.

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
       | Référence : CR-2026-DE661253
       | Statut : En attente
```

#### 3. Suivi d'une demande (extension)

`/statut` affiche une seule demande. `/demandes` affiche toute la liste.

```text
CLIENT | /statut CR-2026-DE661253
BOT    | CR-2026-DE661253
       | 30000.00 DH sur 36 mois
       | Statut : Acceptée
       | Motif : Dossier solide
CLIENT | /statut CR-2026-00000000
BOT    | Aucune de vos demandes ne porte cette référence. Consultez la liste avec /demandes.
CLIENT | /demandes
BOT    | Vos dernières demandes :
       | 
       | CR-2026-DE661253
       | 30000.00 DH sur 36 mois
       | Statut : Acceptée
       | Motif : Dossier solide
       | 
       | CR-2026-64F14B8F
       | 50000.00 DH sur 24 mois
       | Statut : En attente
```

### En cas de panne

Si le service crédit est arrêté, l'application affiche un message clair au lieu d'une erreur technique. Le bot prévient aussi le client. Les données sont conservées et reviennent au redémarrage.

<div align="center">
  <img src="docs/captures/10-service-indisponible.png" alt="Message affiché pendant une panne" width="850" />
</div>

## Technologies

| Domaine | Technologies | Utilité dans le projet |
|---|---|---|
| Services | Java 21, Spring Boot 3.5, Spring Data JPA | Créer les microservices et leurs API |
| Routage et annuaire | Spring Cloud Gateway, Eureka | Une seule entrée, et des services retrouvés par leur nom |
| Appels entre services | OpenFeign, Resilience4J | Lire la fiche d'un client et supporter une panne |
| Interface | Angular 20, keycloak-js | Espace client et espace conseiller |
| Sécurité | Keycloak 19, OpenID Connect, OAuth 2.0, Spring Security | Connexion, rôles et vérification des jetons |
| Messagerie | Apache Kafka 3.9 | Transmettre les dépôts et les décisions |
| Chatbot | Spring AI (serveur et client MCP), Telegram Bot API | Relier Telegram au service crédit |
| Données | H2, une base par microservice métier | Lancer le projet sans installer de base |
| Lancement | Docker Compose, Maven Wrapper, npm | Même environnement sur chaque machine |

## Organisation du projet

```text
ebank-credit/
├── credit-service/          demandes, décisions, statistiques, événements
├── notification-service/    lecture des décisions et notifications
├── customer-service/        clients de la banque
├── ebank-service/           comptes et opérations
├── gateway-service/         point d'entrée et contrôle du jeton
├── discovery-service/       annuaire Eureka
├── mcp-server/              outils MCP du chatbot
├── telegram-bot/            dialogue avec le client
├── frontend/                application Angular
├── keycloak/                realm, rôles et comptes de démonstration
├── kafka/                   configuration de Kafka sans Docker
├── docs/                    guides, contrats, diagrammes et captures
├── docker-compose.yml       Kafka et Keycloak
├── demarrer.ps1             lance tout le projet
└── arreter.ps1              arrête tout le projet
```

## Les services

Chaque dossier possède son propre README avec ses détails.

### 1. Microservice de crédit

C'est le cœur du projet. Il reçoit les demandes d'Angular et de Telegram, les contrôle, les enregistre et gère la décision du conseiller. Il crée aussi les codes d'association Telegram.

- Montant de 1 000 à 1 000 000 DH, durée de 6 à 300 mois.
- Référence unique pour chaque demande.
- Décision définitive, toujours accompagnée d'un motif.
- Compteurs et délai moyen de décision, avec filtre par période.

[Détails du service](credit-service/README.md)

### 2. Microservice de notifications

Il informe le client quand sa demande est traitée. Il ne dépend pas directement du service crédit : il lit les décisions dans Kafka et enregistre les notifications dans sa propre base. S'il est arrêté, il traite les décisions manquées à son redémarrage.

 L'identifiant de l'événement est la clé de la notification : un événement reçu deux fois ne crée donc pas de doublon.

[Détails du service](notification-service/README.md)

### 3. Serveur MCP et chatbot

**MCP** (Model Context Protocol) est un protocole qui expose des outils à un chatbot. Le bot gère la conversation et le serveur MCP exécute l'action demandée, en passant par la Gateway avec son propre jeton.

| Outil MCP | Commande du bot | Effet |
|---|---|---|
| `associerCompte` | `/start CODE` | Relie la conversation au client |
| `deposerDemandeCredit` | `/credit` puis `OUI` | Dépose la demande |
| `suivreDemandes` | `/demandes`, `/statut` | Affiche toutes les demandes ou une seule, avec le statut |

[Détails du serveur MCP](mcp-server/README.md) · [Détails du chatbot](telegram-bot/README.md)

### 4. Clients et comptes (E-Bank d'origine)

Ces deux services viennent de l'application E-Bank de départ. `customer-service` gère les clients. `ebank-service` gère les comptes, les débits, les crédits et les virements.

`ebank-service` demande la fiche du client à `customer-service` avec OpenFeign, en transmettant le jeton de l'utilisateur. Un circuit breaker évite de bloquer l'application si `customer-service` est arrêté.

- Le client voit seulement ses comptes.
- Le conseiller voit tous les clients et tous les comptes.
- Ces données de démonstration sont recréées à chaque démarrage.

[Détails des clients](customer-service/README.md) · [Détails des comptes](ebank-service/README.md)

### 5. Gateway et annuaire

La **Gateway** est la seule adresse connue d'Angular et du serveur MCP. Elle refuse les requêtes sans jeton valide et n'accepte que l'application Angular (CORS).

**Eureka** est l'annuaire : chaque service s'y inscrit au démarrage, et la Gateway y trouve son adresse.

<div align="center">
  <img src="docs/captures/15-eureka.png" alt="Services enregistrés dans Eureka" width="850" />
</div>

## Sécurité

Masquer un bouton dans l'interface ne suffit pas à protéger une API. Les droits sont donc vérifiés par chaque microservice, à partir du jeton signé par Keycloak.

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

### Un client ne voit que ses données

`client2` est connecté juste après les demandes de `client1`. Il voit ses propres comptes et aucune de ces demandes.

<div align="center">
  <img src="docs/captures/14-espace-client2.png" alt="Espace du second client" width="850" />
</div>

### Configuration de Keycloak

Trois rôles sont propres au projet : `CLIENT`, `CONSEILLER` et `BOT`.

<div align="center">
  <img src="docs/captures/16-keycloak-roles.png" alt="Rôles dans Keycloak" width="850" />
</div>

Deux applications ont été ajoutées : `ebank-angular`, publique avec PKCE, et `ebank-mcp`, confidentielle.

<div align="center">
  <img src="docs/captures/17-keycloak-clients.png" alt="Applications dans Keycloak" width="850" />
</div>

Trois comptes fictifs servent à la démonstration.

<div align="center">
  <img src="docs/captures/18-keycloak-utilisateurs.png" alt="Comptes de démonstration" width="850" />
</div>

## Événements Kafka

Le service crédit annonce chaque dépôt (`DEMANDE_CREEE`) et chaque décision (`DEMANDE_TRAITEE`). Le service de notifications garde seulement les décisions.

- Topic `credit-events`, 3 partitions, créé par `credit-service` à son démarrage : démarrer Kafka avant lui.
- Clé du message : référence de la demande, ce qui garde ses événements dans l'ordre.
- Publication après l'enregistrement en base (`AFTER_COMMIT`), avec `acks=all`.
- Groupe de consommation : `notification-service`, `auto-offset-reset=earliest`.
- Adresse du broker modifiable avec la variable `KAFKA_SERVERS`.

Exemple réel, lu dans Kafka après une acceptation (clé : `CR-2026-DE661253`) :

```json
{
  "eventId": "f9d6c8dc-fb9b-4b07-b179-0c5482a0cdb9",
  "type": "DEMANDE_TRAITEE",
  "reference": "CR-2026-DE661253",
  "clientId": "24e9d63c-23d8-442d-ba96-d9e54ec46667",
  "montant": 30000.0,
  "dureeMois": 36,
  "canal": "TELEGRAM",
  "statut": "ACCEPTEE",
  "motif": "Dossier solide",
  "dateDepot": "2026-12-27T14:17:02.369Z",
  "dateDecision": "2026-12-27T14:17:06.413Z"
}
```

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
[client2] GET /api/credits/CR-2026-F89AF898 -> 403
[client2] GET /api/credits/stats -> 403
[client2] PUT /api/credits/CR-2026-F89AF898/decision -> 403
[client2] GET /api/accounts -> 403
[sans jeton] GET /api/credits/stats -> 401
[conseiller1] GET /api/credits/stats -> 200 {"enAttente":1,"acceptees":1,"refusees":1,"delaiMoyenSecondes":2}
[conseiller1] PUT /api/credits/CR-2026-F89AF898/decision -> 409 {"type":"about:blank","title":"Conflict","status":409,"detail":"La demande CR-2026-F89AF898 a déjà été traitée","instance":"/api/credits/CR-2026-F89AF898/decision"}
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

Le message du scénario 10 est visible dans [En cas de panne](#en-cas-de-panne).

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

Les scénarios ont aussi été exécutés de bout en bout avec Kafka et Keycloak dans Docker et un navigateur réel : 33 vérifications réussies. Seule l'API Telegram était simulée : la connexion aux serveurs de Telegram reste à valider avec un token.

## Limites et perspectives

- Si Kafka est arrêté au moment d'un dépôt ou d'une décision, l'opération est enregistrée mais son événement est perdu (erreur journalisée).
- Le serveur MCP fait confiance au bot : il n'écoute que sur `127.0.0.1`.
- Les saisies en cours dans le bot sont gardées en mémoire : un redémarrage les efface, sans créer de demande.
- Pistes d'amélioration : modèle Transactional Outbox, PostgreSQL, images Docker des services et notifications en temps réel.
