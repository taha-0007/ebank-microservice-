# E-Bank frontend

Application Angular standalone (Angular 22, TypeScript strict), authentifiée par Keycloak en
Authorization Code + PKCE (S256). L’API est appelée via `http://localhost:9999`; l’intercepteur
Keycloak ajoute le Bearer token uniquement aux requêtes vers cette adresse.

## Créer le projet et installer les dépendances

Avec Node.js 22.22.3+ (ou 24.15+) et npm :

```bash
npx @angular/cli@22 new frontend --standalone --routing --style=css --strict
cd frontend
npm install keycloak-angular@22 keycloak-js@^26
```

Le projet de ce dépôt est déjà généré et configuré avec ces dépendances. Pour démarrer le serveur
de développement depuis `frontend/` :

```bash
npm install
npm start
```

Ouvrir ensuite `http://localhost:4200`.

## Configuration et fonctionnalités

- Keycloak : `http://localhost:8180`, realm `ebank`, client public `angular-app`.
- Le gateway doit autoriser l’origine `http://localhost:4200` pour les méthodes
  `GET,POST,PUT,PATCH,DELETE,OPTIONS` et les en-têtes de requête. Cette configuration CORS est
  ajoutée à `gateway-service/src/main/resources/application.properties`.
- Client : création et suivi des demandes, code de liaison Telegram.
- Conseiller : tableau filtrable par dates de dépôt, décisions, statistiques des comptes actualisées
  toutes les cinq secondes.
- Le tableau de bord conseiller accepte `from` et `to` au format `YYYY-MM-DD`; ces filtres sont
  appliqués aux demandes selon leur date de dépôt.

## Test manuel

Démarrer les services backend (Keycloak, Eureka, services métier et gateway), puis `npm start`.

1. Se connecter avec `client1` / `client1` : seul le lien « Espace client » est proposé. Vérifier
   la création d’une demande, « Mes demandes » et l’association Telegram.
2. Se déconnecter, puis se connecter avec `advisor1` / `advisor1` : seul le lien conseiller est
   proposé. Vérifier les filtres de dates, les décisions et l’actualisation Analytics.
3. En saisissant directement l’URL d’un espace associé à l’autre rôle, la page « Accès refusé »
   s’affiche.
