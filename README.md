# E-Bank : micro-services, Spring AI, MCP, Angular, Keycloak et Kafka

Projet réalisé par **MISBAH Kaoutar** (Master SDIA, ENSET).

Le projet complète l'application E-Bank avec un **parcours sécurisé de demande de crédit** : dépôt par le client
(depuis Angular ou depuis le chatbot Telegram via MCP), décision du conseiller, événements Kafka et notifications.

![Architecture](docs/architecture.png)

Schéma source : [docs/architecture.svg](docs/architecture.svg).

## 1. Architecture

| Module | Port | Rôle |
|---|---|---|
| `discovery-service` | 8761 | Eureka Server |
| `gateway-service` | 9999 | API Gateway (routes dynamiques `/NOM-DU-SERVICE/**`) |
| `customer-service` | 8056 | Clients (Partie 1, outils MCP) |
| `ebank-service` | 8057 | Comptes bancaires (OpenFeign + Resilience4J, outils MCP) |
| `credit-service` | 8059 | **Demandes de crédit** : API REST, outils MCP, base propre, publication Kafka |
| `notification-service` | 8060 | **Notifications** : consommateur Kafka idempotent, base propre |
| `ebank-bot` | 8058 | Agent IA Spring AI, client MCP, bots Telegram et Discord |
| `angular-front` | 4200 | Interface Angular (client et conseiller) connectée à Keycloak |
| Keycloak | 8180 | Authentification OpenID Connect, rôles `CLIENT` et `CONSEILLER` |
| Kafka / Kafka UI | 9092 / 8090 | Bus d'événements (mode KRaft) et console web |

`ebank-ang-front` est la première version du front (Partie 2). Le travail de cette suite est dans `angular-front`.

### Les deux parcours de dépôt

1. **Angular** : le client se connecte via Keycloak (Authorization Code + PKCE), saisit montant et durée, vérifie le
   récapitulatif, confirme, et reçoit la référence. Le token Bearer est ajouté par un intercepteur, la gateway le
   transmet, et `credit-service` le valide (Spring Security, serveur de ressources OAuth2).
2. **Telegram via MCP** :
   - Le client ouvre la page **Telegram** dans Angular (session authentifiée) et génère un **code à usage unique**.
   - Il envoie `/link CODE` au bot : `credit-service` associe son `chatId` Telegram à son identité Keycloak.
   - Le chatbot recueille montant et durée, appelle l'outil MCP `prepare_credit_request` (validation, aucune création),
     récapitule et attend une confirmation explicite, puis appelle `submit_credit_request` (`confirmed=true`)
     et renvoie la référence.
   - Un échange interrompu avant confirmation n'appelle jamais l'outil de dépôt : aucune demande n'est créée.

Les deux canaux passent par **le même `CreditRequestService`** : mêmes règles de validation, même statut « En attente »,
même rattachement à l'identité vérifiée (claim `sub` du token ou association Telegram), mêmes événements Kafka,
mêmes indicateurs du tableau de bord.

### Sécurité (Keycloak, OAuth 2.0, Spring Security)

| Action | CLIENT | CONSEILLER |
|---|---|---|
| Déposer une demande, `POST /api/credits` | oui | non |
| Consulter ses demandes, `GET /api/credits/mine` | oui | non |
| Consulter une demande, `GET /api/credits/{ref}` | uniquement la sienne (sinon 403) | toutes |
| Lister, filtrer, tableau de bord | 403 | oui |
| Accepter / refuser (motif obligatoire) | 403 | oui |
| Notifications `/api/notifications/**` | oui | 403 |

Les droits sont appliqués **côté serveur** (`SecurityConfig` de chaque service), pas seulement dans Angular.

Pour Telegram, le modèle de langage **ne choisit jamais** l'identité : `chatId` et la clé technique sont retirés du schéma
des outils et injectés par le code du bot (`CreditToolCallback`), à partir du vrai `chatId` de la conversation.
Un utilisateur ne peut donc pas agir au nom d'un autre en manipulant le prompt.

### Événements Kafka

| Topic | Publié | Clé | Consommé par |
|---|---|---|---|
| `credit.request.created` | à la création d'une demande (Angular ou Telegram) | référence | (disponible pour une extension) |
| `credit.request.decided` | après la décision du conseiller | référence | `notification-service` (groupe `notification-service`) |

- Les événements sont publiés **après le commit** de la base (`@TransactionalEventListener(AFTER_COMMIT)`).
- Chaque événement possède un **`eventId` unique** (UUID). Le rejeu republie le même `eventId`.
- `notification-service` est **idempotent** : vérification `existsByEventId` + contrainte d'unicité en base.
- Le groupe de consommateurs conserve ses offsets : un consommateur arrêté retrouve les événements manqués à son redémarrage.
- Limite connue : sans pattern *outbox*, un événement peut être perdu si Kafka est indisponible juste après le commit.

## 2. Prérequis

Java 21, Maven (ou `mvnw`), Node 20+, Docker Desktop, un bot Telegram (BotFather) et une clé OpenAI.

## 3. Lancement

### 3.1 Infrastructure (Kafka, Kafka UI, Keycloak)

```powershell
docker compose up -d
```

- Keycloak : http://localhost:8180 (admin / admin). Le realm **ebank** est importé automatiquement depuis `keycloak/realm-ebank.json`.
- Kafka UI : http://localhost:8090

### 3.2 Variables d'environnement (jamais dans le code)

```powershell
$env:OPENAI_API_KEY="..."
$env:TELEGRAM_TOKEN="..."            # token donné par BotFather
$env:TELEGRAM_BOT_USERNAME="MonBot"  # nom d'utilisateur de votre bot
$env:DISCORD_TOKEN="..."
$env:BOT_API_KEY="une-cle-partagee"  # optionnel (valeur de démo par défaut, identique dans credit-service et ebank-bot)
```

### 3.3 Micro-services (un terminal par service, dans cet ordre)

```powershell
cd discovery-service;     .\mvnw spring-boot:run
cd customer-service;      .\mvnw spring-boot:run
cd ebank-service;         .\mvnw spring-boot:run
cd credit-service;        .\mvnw spring-boot:run
cd notification-service;  .\mvnw spring-boot:run
cd gateway-service;       .\mvnw spring-boot:run
cd ebank-bot;             .\mvnw spring-boot:run     # après credit-service (client MCP)
```

### 3.4 Front Angular

```powershell
cd angular-front
npm install
npm start
```

http://localhost:4200 redirige vers la connexion Keycloak.

### 3.5 Configuration de Kafka

- Brokers : `localhost:9092` (variable `KAFKA_BOOTSTRAP_SERVERS` pour changer).
- Les topics `credit.request.created` et `credit.request.decided` (3 partitions) sont créés au démarrage par `credit-service` et `notification-service`.
- Producteur : `acks=all`, clé et valeur `String` (valeur = JSON de l'événement).
- Consommateur : groupe `notification-service`, `auto-offset-reset=earliest`, validation manuelle des offsets désactivée (commit par Spring Kafka après traitement).
- Voir les messages : Kafka UI, ou
  `docker exec ebank-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic credit.request.decided --from-beginning --property print.key=true`

## 4. Comptes de démonstration (données fictives)

| Utilisateur | Mot de passe | Rôle | Note |
|---|---|---|---|
| `client1` | `client1` | CLIENT | Amina Alaoui, utilisé pour les deux dépôts |
| `client2` | `client2` | CLIENT | Youssef Bennani, possède `CRD-DEMO-0001` (en attente) et `CRD-DEMO-0002` (acceptée) |
| `conseiller1` | `conseiller1` | CONSEILLER | Salma Idrissi |

## 5. Scénarios à tester

Rapide : `.\scripts\demo-scenario.ps1` exécute les scénarios d'API (droits, décision, notifications, rejeu) et affiche PASS/FAIL.
Détaillé : importer `docs/postman/EBank-Credit.postman_collection.json` dans Postman (lancer d'abord le dossier « 0 - Tokens »).
Swagger : http://localhost:8059/swagger-ui.html (bouton Authorize : coller le token).

1. **Deux dépôts avec le même compte client** : connecté en `client1`, déposer une demande depuis Angular (*Déposer une demande*).
   Puis associer Telegram (page *Telegram*, `/link CODE`) et déposer une seconde demande depuis le chatbot
   (« Je veux demander un crédit de 40000 MAD sur 48 mois », puis répondre « oui »).
2. **Espace client** : les deux demandes apparaissent dans *Mes demandes* (colonne Canal : Application web / Telegram).
3. **Conseiller** : en `conseiller1`, la page *Demandes* liste les deux demandes. Traiter celle venant de Telegram
   (motif obligatoire), vérifier le *Tableau de bord* (compteurs, délai moyen, filtre de période, répartition par canal)
   et le nouveau statut dans l'espace de `client1`.
4. **Droits** : `client2` ne peut pas lire la demande de `client1` (403) ; un client n'accède ni au tableau de bord ni à la décision (403).
5. **Telegram interrompu** : démarrer une demande dans le chatbot, donner montant et durée, puis ne pas confirmer (ou répondre « non »).
   *Mes demandes* ne contient aucune nouvelle demande.
6. **Notifications et reprise** : arrêter `notification-service`, traiter une demande, redémarrer le service :
   la notification apparaît dans *Notifications* du client.
7. **Idempotence** : bouton *Rejouer l'événement* (ou `POST /api/credits/{ref}/replay-decision`) : le même `eventId` est republié,
   et la notification n'existe qu'en un seul exemplaire.
8. **Extension : suivi des demandes via Telegram** : dans le chatbot, demander « Où en sont mes demandes ? ».
   L'outil MCP `list_my_credit_requests` renvoie le statut de **ses propres** demandes uniquement
   (le `chatId` est injecté par le bot, pas choisi par le modèle).

## 6. Captures d'écran

Les images attendues sont listées dans [docs/screenshots/README.md](docs/screenshots/README.md).
Une fois ajoutées au dossier `docs/screenshots/`, elles s'affichent ci-dessous.

| Scénario | Capture |
|---|---|
| Keycloak : realm et comptes | ![](docs/screenshots/01-keycloak-realm-utilisateurs.png) |
| Dépôt depuis Angular | ![](docs/screenshots/02-angular-depot-reference.png) |
| Association Telegram | ![](docs/screenshots/03-angular-association-telegram.png) |
| Dépôt depuis Telegram (récapitulatif, confirmation, référence) | ![](docs/screenshots/04-telegram-depot-confirmation.png) |
| Mes demandes (deux canaux) | ![](docs/screenshots/05-client-mes-demandes-deux-canaux.png) |
| Conseiller : liste des deux demandes | ![](docs/screenshots/06-conseiller-liste-demandes.png) |
| Conseiller : traitement de la demande Telegram | ![](docs/screenshots/07-conseiller-decision-telegram.png) |
| Tableau de bord mis à jour | ![](docs/screenshots/08-conseiller-dashboard.png) |
| Statut mis à jour côté client | ![](docs/screenshots/09-client-statut-mis-a-jour.png) |
| 403 : demande d'un autre client | ![](docs/screenshots/10-droits-autre-client-403.png) |
| 403 : tableau de bord et décision refusés à un client | ![](docs/screenshots/11-droits-dashboard-decision-403.png) |
| Telegram interrompu : aucune demande créée | ![](docs/screenshots/12-telegram-interrompu-aucune-demande.png) |
| Kafka UI : topics et clé = référence | ![](docs/screenshots/13-kafka-ui-messages.png) |
| Notification après redémarrage du consommateur | ![](docs/screenshots/14-notification-apres-redemarrage.png) |
| Rejeu : aucun doublon | ![](docs/screenshots/15-rejeu-aucun-doublon.png) |
| Extension : suivi via Telegram | ![](docs/screenshots/16-extension-suivi-telegram.png) |
| Résultat du script de scénarios | ![](docs/screenshots/17-script-scenarios-pass.png) |

## 7. Choix techniques et limites

- Bases H2 en mode fichier (`./data/`), une par service (`credit-db`, `notification-db`) : les données survivent au redémarrage.
- Un seul monétaire : MAD. Règles : montant 1 000 à 1 000 000, durée 6 à 360 mois (mêmes règles pour les deux canaux).
- La confirmation Telegram est portée par le dialogue (prompt système + outil `submit_credit_request` qui exige `confirmed=true`).
- Les secrets (clé OpenAI, tokens) ne sont jamais committés : variables d'environnement.
- Pistes d'amélioration : pattern outbox pour Kafka, client OAuth2 (client credentials) pour les appels du bot, tests d'intégration avec Testcontainers.
