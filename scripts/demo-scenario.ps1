# Scenarios automatises de l'API (PowerShell). Prerequis : docker compose up -d et tous les services demarres.
# Usage :  .\scripts\demo-scenario.ps1
param(
    [string]$Gateway = "http://localhost:9999",
    [string]$Keycloak = "http://localhost:8180"
)
$ErrorActionPreference = "Stop"
$script:failed = 0

function Get-Token($user) {
    $body = @{ grant_type = "password"; client_id = "ebank-angular"; username = $user; password = $user }
    (Invoke-RestMethod -Method Post -Uri "$Keycloak/realms/ebank/protocol/openid-connect/token" `
        -Body $body -ContentType "application/x-www-form-urlencoded").access_token
}

function Call-Api($Method, $Path, $Token, $Body) {
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $params = @{ Method = $Method; Uri = "$Gateway$Path"; Headers = $headers; UseBasicParsing = $true }
    if ($null -ne $Body) {
        $params["Body"] = ($Body | ConvertTo-Json)
        $params["ContentType"] = "application/json"
    }
    try {
        $r = Invoke-WebRequest @params
        $json = $null
        if ($r.Content) { $json = $r.Content | ConvertFrom-Json }
        return @{ Status = [int]$r.StatusCode; Json = $json }
    } catch {
        $code = 0
        if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
        return @{ Status = $code; Json = $null }
    }
}

function Check($name, $ok) {
    if ($ok) { Write-Host "[PASS] $name" -ForegroundColor Green }
    else { Write-Host "[FAIL] $name" -ForegroundColor Red; $script:failed++ }
}

Write-Host "`n== Tokens Keycloak ==" -ForegroundColor Cyan
$c1 = Get-Token "client1"; $c2 = Get-Token "client2"; $adv = Get-Token "conseiller1"
Check "Tokens obtenus pour client1, client2 et conseiller1" ($c1 -and $c2 -and $adv)

Write-Host "`n== Depot et espace client ==" -ForegroundColor Cyan
$r = Call-Api "POST" "/CREDIT-SERVICE/api/credits" $c1 @{ amount = 25000; durationMonths = 36 }
Check "client1 depose une demande (201, statut En attente)" ($r.Status -eq 201 -and $r.Json.status -eq "PENDING")
$ref = $r.Json.reference
Write-Host "Reference : $ref"
$r = Call-Api "GET" "/CREDIT-SERVICE/api/credits/mine" $c1 $null
Check "La demande apparait dans l'espace client1" ($r.Status -eq 200 -and (@($r.Json | Where-Object { $_.reference -eq $ref }).Count -eq 1))
$r = Call-Api "POST" "/CREDIT-SERVICE/api/credits" $c1 @{ amount = 10; durationMonths = 36 }
Check "Depot invalide refuse (400)" ($r.Status -eq 400)

Write-Host "`n== Droits appliques cote serveur ==" -ForegroundColor Cyan
$r = Call-Api "GET" "/CREDIT-SERVICE/api/credits/$ref" $c2 $null
Check "client2 ne peut pas lire la demande de client1 (403)" ($r.Status -eq 403)
$r = Call-Api "GET" "/CREDIT-SERVICE/api/credits/dashboard" $c1 $null
Check "Un client ne peut pas acceder au tableau de bord (403)" ($r.Status -eq 403)
$r = Call-Api "POST" "/CREDIT-SERVICE/api/credits/$ref/accept" $c1 @{ reason = "test" }
Check "Un client ne peut pas prendre de decision (403)" ($r.Status -eq 403)
$r = Call-Api "GET" "/CREDIT-SERVICE/api/credits/mine" $null $null
Check "Sans token : 401" ($r.Status -eq 401)

Write-Host "`n== Conseiller ==" -ForegroundColor Cyan
$r = Call-Api "GET" "/CREDIT-SERVICE/api/credits" $adv $null
Check "Le conseiller voit la demande" ($r.Status -eq 200 -and (@($r.Json | Where-Object { $_.reference -eq $ref }).Count -eq 1))
$r = Call-Api "GET" "/CREDIT-SERVICE/api/credits/dashboard" $adv $null
Check "Tableau de bord accessible au conseiller" ($r.Status -eq 200)
if ($r.Json) {
    Write-Host ("  En attente={0} Acceptees={1} Refusees={2} Delai moyen={3}" -f $r.Json.pending, $r.Json.accepted, $r.Json.refused, $r.Json.averageDecisionHuman)
}
$r = Call-Api "POST" "/CREDIT-SERVICE/api/credits/$ref/accept" $adv @{ reason = "Dossier complet" }
Check "Le conseiller accepte la demande avec un motif" ($r.Status -eq 200 -and $r.Json.status -eq "ACCEPTED")
$r = Call-Api "POST" "/CREDIT-SERVICE/api/credits/$ref/refuse" $adv @{ reason = "Changement d'avis" }
Check "Une demande traitee conserve sa decision (409)" ($r.Status -eq 409)

Write-Host "`n== Notifications (Kafka) ==" -ForegroundColor Cyan
Start-Sleep -Seconds 4
$r = Call-Api "GET" "/NOTIFICATION-SERVICE/api/notifications/mine" $c1 $null
Check "client1 recoit une notification pour $ref" ($r.Status -eq 200 -and (@($r.Json | Where-Object { $_.reference -eq $ref }).Count -eq 1))
$r = Call-Api "POST" "/CREDIT-SERVICE/api/credits/$ref/replay-decision" $adv $null
Check "Rejeu du meme evenement (meme eventId)" ($r.Status -eq 200)
Start-Sleep -Seconds 4
$r = Call-Api "GET" "/NOTIFICATION-SERVICE/api/notifications/mine" $c1 $null
Check "Aucun doublon apres le rejeu" ($r.Status -eq 200 -and (@($r.Json | Where-Object { $_.reference -eq $ref }).Count -eq 1))

Write-Host ""
if ($script:failed -eq 0) { Write-Host "Tous les scenarios sont passes." -ForegroundColor Green }
else { Write-Host "$($script:failed) verification(s) en echec." -ForegroundColor Red; exit 1 }
