# Projet E-Bank — Suite V2

Application de banque en ligne composée de microservices Spring Boot. Elle couvre la gestion des
clients, des comptes et des demandes de crédit, l’authentification Keycloak, l’intégration Kafka
pour les statistiques et des parcours conversationnels via Discord et Telegram.

Les demandes de crédit peuvent être déposées de deux façons :

- **Angular** : le client authentifié envoie une demande REST à `credit-service` ; le canal est
  `ANGULAR`.
- **Telegram** : l’utilisateur lie son compte avec `/bind <code>`, puis le bot appelle les outils
  MCP de `credit-service` pour créer la demande ; le canal est `TELEGRAM`.

Keycloak émet les jetons OIDC/JWT. Les routes et actions client/conseiller sont protégées par les
rôles `CLIENT` et `ADVISOR`. Le bot peut également invoquer les outils MCP de `customer-service`,
`ebank-service` et `credit-service`; son agent IA utilise OpenAI.

## Architecture

```mermaid
flowchart LR
    Angular["Navigateur Angular<br/>Client et conseiller :4200"]
    Keycloak["Keycloak 26<br/>realm ebank<br/>client angular-app :8180"]
    Gateway["API Gateway :9999<br/>routes REST + CORS"]
    Eureka["Eureka :8761"]

    subgraph Backend["Services Spring Boot"]
        Customer["customer-service :8056<br/>MCP Streamable"]
        Ebank["ebank-service :8057<br/>MCP Streamable"]
        Credit["credit-service :8059<br/>MCP Streamable<br/>rôles CLIENT / ADVISOR"]
        Analytics["analytics-service :8060<br/>Kafka Streams<br/>rôle ADVISOR"]
    end

    CustomerDB[("H2<br/>customer-db")]
    AccountsDB[("H2<br/>accounts-db")]
    CreditDB[("H2<br/>credit-db")]
    Kafka[("Kafka :9092<br/>bank-operations")]

    Telegram["Telegram<br/>@taha_ebank_credit_bot"]
    Bot["ebank-bot :8058<br/>Telegram / Discord<br/>client MCP + agent IA"]
    LLM["OpenAI LLM"]

    Angular <-->|"OIDC Authorization Code + PKCE<br/>JWT Bearer sur les appels REST"| Keycloak
    Angular <-->|"REST via Gateway"| Gateway
    Gateway <--> Customer
    Gateway <--> Ebank
    Gateway <--> Credit
    Gateway <--> Analytics

    Eureka -. "enregistrement / découverte" .-> Gateway
    Eureka -. "enregistrement / découverte" .-> Customer
    Eureka -. "enregistrement / découverte" .-> Ebank
    Eureka -. "enregistrement / découverte" .-> Credit
    Eureka -. "enregistrement / découverte" .-> Analytics

    Customer --> CustomerDB
    Ebank --> AccountsDB
    Credit --> CreditDB
    Ebank <-->|"OpenFeign : clients"| Customer
    Ebank -->|"événements d’opérations"| Kafka
    Kafka -->|"Kafka Streams, store account-stats-store"| Analytics

    Telegram <-->|"messages / commandes"| Bot
    Bot <-->|"MCP Streamable"| Credit
    Bot <-->|"MCP Streamable"| Ebank
    Bot <-->|"MCP Streamable"| Customer
    Bot <-->|"requêtes IA"| LLM
```

Le tableau Analytics lit les statistiques exposées par `analytics-service` via le Gateway et se
rafraîchit toutes les cinq secondes. Les opérations publiées sur Kafka alimentent le store
`account-stats-store`.

## Services et ports

| Composant | Port | Rôle |
|---|---:|---|
| Keycloak | 8180 | OIDC, realm `ebank`, rôles `CLIENT` et `ADVISOR` |
| discovery-service (Eureka) | 8761 | Registre de services |
| gateway-service | 9999 | Entrée REST; routes `/customer-service/**`, `/ebank-service/**`, `/credit-service/**`, `/analytics-service/**`; CORS pour `http://localhost:4200` |
| customer-service | 8056 | API et outils MCP clients; H2 `customer-db` |
| ebank-service | 8057 | API et outils MCP comptes, OpenFeign clients, producteur Kafka; H2 `accounts-db` |
| ebank-bot | 8058 | Agent Spring AI, client MCP, bots Discord et Telegram |
| credit-service | 8059 | Demandes de crédit et liaison Telegram; H2 `credit-db`; rôles `CLIENT` et `ADVISOR` |
| analytics-service | 8060 | API de statistiques et Kafka Streams; rôle `ADVISOR` |
| Kafka KRaft | 9092 | Topic `bank-operations` |
| frontend Angular | 4200 | Espaces client et conseiller |

Les services exposent aussi leurs endpoints MCP Streamable selon leur configuration. Les données
H2 sont locales aux services; les opérations Kafka sont publiées sur `bank-operations`.

## Prérequis

- Java 21.
- Maven (ou le wrapper `mvnw.cmd` fourni).
- Docker Desktop avec Docker Compose.
- Node.js compatible Angular 22 (Node 22.22.3+ ou 24.15+) et npm. L’Angular CLI est déjà une
  dépendance locale du frontend; `npx` est disponible pour l’utiliser.
- Une clé OpenAI dans `OPENAI_API_KEY` pour les fonctions IA du bot.
- Comptes/tokens Discord et Telegram seulement si ces intégrations sont utilisées. Le bot Telegram
  de démonstration est `@taha_ebank_credit_bot`.

## Variables d’environnement du bot dans IntelliJ

Dans **Run/Debug Configurations → ebank-bot → Environment variables**, renseigner les valeurs
appropriées pour l’environnement local :

| Variable | Utilisation |
|---|---|
| `OPENAI_API_KEY` | Accès au modèle OpenAI utilisé par l’agent |
| `DISCORD_TOKEN` | Token du bot Discord, si Discord est activé |
| `TELEGRAM_BOT_TOKEN` | Token du bot Telegram obtenu auprès de BotFather |
| `TELEGRAM_BOT_USERNAME` | Nom Telegram sans `@`, par exemple `taha_ebank_credit_bot` |

Ne placez aucune vraie clé ou aucun token dans ce README, dans les fichiers `application.properties`
ou dans Git. Gardez les valeurs dans la configuration d’exécution locale ou dans un gestionnaire
de secrets.

## Démarrage local

Lancer les commandes depuis la racine du dépôt. Démarrer chaque application Spring Boot dans un
terminal séparé et respecter l’ordre suivant.

1. Démarrer Keycloak et Kafka :

   ```powershell
   docker compose up -d
   ```

   Keycloak est disponible sur `http://localhost:8180` (console locale `admin` / `admin`); Kafka
   écoute sur `localhost:9092`. L’import du realm est monté depuis `keycloak/import`.

2. Démarrer les services Spring Boot dans cet ordre :

   ```powershell
   .\mvnw.cmd -f discovery-service\pom.xml spring-boot:run
   .\mvnw.cmd -f gateway-service\pom.xml spring-boot:run
   .\mvnw.cmd -f customer-service\pom.xml spring-boot:run
   .\mvnw.cmd -f ebank-service\pom.xml spring-boot:run
   .\mvnw.cmd -f credit-service\pom.xml spring-boot:run
   .\mvnw.cmd -f analytics-service\pom.xml spring-boot:run
   .\mvnw.cmd -f ebank-bot\pom.xml spring-boot:run
   ```

   Pour le bot, configurer au préalable ses variables d’environnement dans IntelliJ ou dans le
   terminal utilisé pour le démarrer.

3. Démarrer Angular dans un autre terminal :

   ```powershell
   Set-Location frontend
   npm install
   npm start
   ```

   Ouvrir `http://localhost:4200`.

## Comptes de démonstration

Realm Keycloak : `ebank` — client public Angular : `angular-app`.

| Identifiant | Mot de passe local | Rôle | Claim |
|---|---|---|---|
| `client1` | `client1` | `CLIENT` | `customerId=1` |
| `client2` | `client2` | `CLIENT` | `customerId=2` |
| `advisor1` | `advisor1` | `ADVISOR` | — |

Ces mots de passe sont des identifiants de démonstration locaux; ne les réutilisez pas dans un
environnement réel.

## Scénarios de démonstration

1. **Dépôt Angular** — se connecter comme `client1`, soumettre un montant et une durée, confirmer,
   puis relever la référence `CR-AAAA-XXXX` et le statut `PENDING`.
2. **Liaison et dépôt Telegram** — depuis Angular, générer un code de liaison puis envoyer
   `/bind <code>` au bot. Envoyer `/credit`, saisir montant et durée, vérifier le récapitulatif,
   confirmer et relever la référence de canal `TELEGRAM`.
3. **Annulation Telegram** — commencer `/credit`, saisir au besoin le montant et la durée, puis
   envoyer `/annuler` (ou `/cancel`) avant la confirmation. Comparer la liste `/my` avant/après :
   aucune demande supplémentaire ne doit être créée.
4. **Décision conseiller** — se connecter comme `advisor1`; vérifier les demandes `ANGULAR` et
   `TELEGRAM`, traiter la demande Telegram (acceptation ou refus avec motif), puis vérifier les
   compteurs, le délai moyen, le filtre de période et le statut côté `client1`.
5. **Sécurité** — vérifier qu’un token `client2` ne peut pas lire la demande de `client1` et qu’un
   token `client1` ne peut ni consulter le dashboard conseiller ni décider une demande.
6. **Kafka / Analytics** — poster un `CREDIT` ou `DEBIT` sur `/ebank-service/accounts/{id}/operations`;
   vérifier que le compte et `operationCount` apparaissent dans le dashboard Analytics Angular
   après le rafraîchissement (5 s). Seuls les comptes avec au moins une opération sont affichés.
7. **Suivi Telegram (extension choisie)** — envoyer `/status`, `/statut`, « mes demandes » ou
   « suivi »; vérifier les demandes appartenant au compte lié. Sans liaison, le bot invite à utiliser
   `/bind <code>`.

Les étapes détaillées et les appels PowerShell prêts à copier sont dans
[`docs/DEMO.md`](docs/DEMO.md).

## Extension choisie : suivi des demandes via Telegram (MCP)

`credit-service` expose l’outil MCP `getMyCreditApplications(telegramChatId)`. Il recherche le
binding du chat, puis ne retourne que les demandes du `customerId` de ce binding, de la plus récente
à la plus ancienne. Le bot route `/status`, `/statut`, « mes demandes » et « suivi » vers cet outil;
chaque demande est affichée avec sa référence, son montant, sa durée, son statut, son canal, sa date
et, si elle est refusée, son motif. Un chat non lié reçoit l’instruction de générer un code dans
Angular et d’envoyer `/bind <code>`.
