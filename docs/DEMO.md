# Démonstration E-Bank — checklist et commandes

## Préparation

- [ ] Démarrer Docker Desktop puis `docker compose up -d`.
- [ ] Démarrer les services dans l’ordre : `discovery-service`, `gateway-service`,
      `customer-service`, `ebank-service`, `credit-service`, `analytics-service`, `ebank-bot`.
- [ ] Démarrer `frontend` avec `npm install` puis `npm start`.
- [ ] Vérifier Keycloak sur `http://localhost:8180` et Angular sur `http://localhost:4200`.
- [ ] Pour Discord/Telegram, configurer les tokens uniquement dans l’environnement local du bot.

## Scénarios

### 1. Demande de crédit Angular

1. Se connecter dans Angular avec `client1` / `client1`.
2. Saisir un montant et une durée, puis confirmer.
3. Vérifier la référence `CR-AAAA-XXXX`, le statut `PENDING` et le canal `ANGULAR`.

### 2. Dépôt via Telegram

1. Dans l’espace client Angular, choisir **Associer Telegram** et générer un code.
2. Dans Telegram, envoyer `/bind <code>` au bot `@taha_ebank_credit_bot`.
3. Envoyer `/credit`, saisir le montant, saisir la durée et vérifier le récapitulatif.
4. Envoyer `confirmer`; relever la référence et vérifier le canal `TELEGRAM`.

### 3. Interruption avant confirmation

1. Démarrer une conversation `/credit` et saisir les informations sans confirmer.
2. Envoyer `/annuler` (ou `/cancel`), ou quitter la conversation avant la confirmation.
3. Comparer le nombre de demandes de `client1` via `/credit-service/api/credit-applications/my`
   avant et après : il ne doit pas augmenter.

### 4. Décision conseiller

1. Se connecter dans Angular avec `advisor1` / `advisor1`.
2. Vérifier la demande Angular et la demande Telegram.
3. Accepter ou refuser la demande Telegram (le refus requiert un motif).
4. Vérifier le statut, les compteurs, le délai moyen et le filtre de période du dashboard conseiller.
5. Revenir dans l’espace de `client1` et vérifier le statut et le motif éventuel.

### 5. Contrôle d’accès

- Avec `client2`, demander la demande de `client1` par son ID : réponse attendue `403` ou `404`.
- Avec `client1`, appeler `GET /credit-service/api/advisor/dashboard` ou
  `POST /credit-service/api/advisor/applications/{id}/decide` : réponse attendue `403`.

### 6. Kafka et Analytics

1. Récupérer un compte avec `GET /ebank-service/accounts`.
2. Envoyer un `CREDIT` ou un `DEBIT` sur
   `POST /ebank-service/accounts/{id}/operations`.
3. Vérifier `GET /analytics-service/api/analytics/stats`, puis le tableau Angular après un cycle de
   polling (5 secondes). Le tableau ne doit afficher que les comptes avec `operationCount >= 1`.

### 7. Extension — suivi via Telegram/MCP

- Après liaison, envoyer `/status`, `/statut`, « mes demandes » ou « suivi ».
- Vérifier que seules les demandes du `customerId` associé sont affichées.
- Sans liaison, vérifier l’invitation à générer un code dans Angular et à envoyer `/bind <code>`.

## Tests REST PowerShell

Les commandes ci-dessous utilisent les identifiants de démonstration du realm local. Les jetons
sont conservés dans des variables PowerShell et ne sont ni affichés ni écrits dans un fichier.

```powershell
$gateway = 'http://localhost:9999'
$tokenUri = 'http://localhost:8180/realms/ebank/protocol/openid-connect/token'

function Get-DemoToken {
    param(
        [Parameter(Mandatory = $true)][string]$Username,
        [Parameter(Mandatory = $true)][string]$Password
    )

    $tokenResponse = Invoke-RestMethod `
        -Method Post `
        -Uri $tokenUri `
        -ContentType 'application/x-www-form-urlencoded' `
        -Body @{
            grant_type = 'password'
            client_id = 'angular-app'
            username = $Username
            password = $Password
        }
    return $tokenResponse.access_token
}

$client1Token = Get-DemoToken -Username 'client1' -Password 'client1'
$client2Token = Get-DemoToken -Username 'client2' -Password 'client2'
$advisorToken = Get-DemoToken -Username 'advisor1' -Password 'advisor1'

$client1Headers = @{ Authorization = \"Bearer $client1Token\" }
$client2Headers = @{ Authorization = \"Bearer $client2Token\" }
$advisorHeaders = @{ Authorization = \"Bearer $advisorToken\" }
```

### Créer et lire une demande client

```powershell
$applicationBody = @{
    amount = 12000
    durationMonths = 24
} | ConvertTo-Json

$angularApplication = Invoke-RestMethod `
    -Method Post `
    -Uri \"$gateway/credit-service/api/credit-applications\" `
    -Headers $client1Headers `
    -ContentType 'application/json' `
    -Body $applicationBody

$angularApplication | Select-Object id, reference, status, channel

$clientApplications = Invoke-RestMethod `
    -Uri \"$gateway/credit-service/api/credit-applications/my\" `
    -Headers $client1Headers
$clientApplications
```

### Générer un code de liaison

```powershell
$bindingCode = Invoke-RestMethod `
    -Method Post `
    -Uri \"$gateway/credit-service/api/telegram/bind-code\" `
    -Headers $client1Headers

Write-Host \"Code à envoyer au bot avec /bind : $($bindingCode.code)\"
```

### Lister, décider et filtrer le tableau conseiller

```powershell
$advisorApplications = @(
    Invoke-RestMethod `
        -Uri \"$gateway/credit-service/api/advisor/applications\" `
        -Headers $advisorHeaders
)
$advisorApplications | Select-Object id, reference, status, channel

$telegramApplication = $advisorApplications |
    Where-Object { $_.channel -eq 'TELEGRAM' } |
    Select-Object -First 1

$decisionBody = @{
    status = 'REJECTED'
    rejectionReason = 'Pièces justificatives manquantes'
} | ConvertTo-Json

Invoke-RestMethod `
    -Method Post `
    -Uri \"$gateway/credit-service/api/advisor/applications/$($telegramApplication.id)/decide\" `
    -Headers $advisorHeaders `
    -ContentType 'application/json' `
    -Body $decisionBody

$from = (Get-Date).AddDays(-30).ToString('yyyy-MM-dd')
$to = (Get-Date).ToString('yyyy-MM-dd')
Invoke-RestMethod `
    -Uri \"$gateway/credit-service/api/advisor/dashboard?from=$from&to=$to\" `
    -Headers $advisorHeaders
```

### Vérifier l’isolation entre clients et le rôle conseiller

```powershell
try {
    Invoke-RestMethod `
        -Uri \"$gateway/credit-service/api/credit-applications/$($angularApplication.id)\" `
        -Headers $client2Headers
    Write-Warning 'La lecture cross-client aurait dû être refusée.'
} catch {
    Write-Host \"HTTP attendu (403/404) : $([int]$_.Exception.Response.StatusCode)\"
}

try {
    Invoke-RestMethod `
        -Uri \"$gateway/credit-service/api/advisor/dashboard\" `
        -Headers $client1Headers
    Write-Warning 'L’accès client au dashboard conseiller aurait dû être refusé.'
} catch {
    Write-Host \"HTTP attendu (403) : $([int]$_.Exception.Response.StatusCode)\"
}
```

### Publier une opération et lire les statistiques

```powershell
$accounts = @(Invoke-RestMethod -Uri \"$gateway/ebank-service/accounts\")
if ($accounts.Count -eq 0) {
    throw 'Aucun compte disponible : créer un compte de démonstration avant ce scénario.'
}
$accountId = $accounts[0].id

$operationBody = @{
    type = 'CREDIT'
    amount = 50
} | ConvertTo-Json

Invoke-RestMethod `
    -Method Post `
    -Uri \"$gateway/ebank-service/accounts/$accountId/operations\" `
    -ContentType 'application/json' `
    -Body $operationBody

Start-Sleep -Seconds 5
Invoke-RestMethod `
    -Uri \"$gateway/analytics-service/api/analytics/stats\" `
    -Headers $advisorHeaders
```
