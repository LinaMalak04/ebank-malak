# Lance tout le projet : Kafka et Keycloak avec Docker, puis les services et Angular.
Set-Location $PSScriptRoot
$services = 'discovery-service','customer-service','ebank-service','credit-service','notification-service','gateway-service','mcp-server'
$ports = 8761,8084,8085,8081,8082,9999,4200   # 8083 : le serveur MCP écoute seulement sur 127.0.0.1

function Wait-Url($url, $secondes) {
    $fin = (Get-Date).AddSeconds($secondes)
    while ((Get-Date) -lt $fin) {
        try { Invoke-WebRequest $url -UseBasicParsing -TimeoutSec 5 | Out-Null; return $true }
        catch { if ($_.Exception.Response) { return $true } }   # 401 : le service répond
        Start-Sleep 2
    }
    return $false
}

docker info --format '{{.ServerVersion}}' | Out-Null
if ($LASTEXITCODE -ne 0) { Write-Host "Ouvrir Docker Desktop, attendre qu'il soit prêt, puis relancer ce script." -ForegroundColor Red; exit 1 }

$occupes = Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue | Where-Object { $ports -contains $_.LocalPort } | Select-Object -ExpandProperty LocalPort -Unique
if ($occupes) {
    Write-Host "Ports déjà utilisés : $($occupes -join ', '). Lancer arreter.ps1, ou arrêter le conteneur concerné :" -ForegroundColor Red
    docker ps --format '{{.Names}}  {{.Ports}}'
    exit 1
}

Write-Host '1/4  Kafka et Keycloak (Docker)...'
docker compose up -d
if ($LASTEXITCODE -ne 0) { exit 1 }

Write-Host '2/4  Compilation...'
if ($services | Where-Object { -not (Test-Path "$_\target\$_-1.0.0.jar") }) {
    .\mvnw.cmd -q package -DskipTests
    if ($LASTEXITCODE -ne 0) { exit 1 }
}
if (-not (Test-Path 'frontend\node_modules')) { npm.cmd install --prefix frontend --no-audit --no-fund }

if (-not (Wait-Url 'http://localhost:8180/realms/ebank-realm' 300)) { Write-Host 'Keycloak ne répond pas : docker compose logs keycloak' -ForegroundColor Red; exit 1 }

Write-Host '3/4  Services Spring Boot...'
New-Item -ItemType Directory -Force logs | Out-Null
Remove-Item logs\pids.txt -ErrorAction SilentlyContinue
foreach ($s in $services) {
    $p = Start-Process java -ArgumentList '-Xmx384m', '-jar', "$s\target\$s-1.0.0.jar" -WindowStyle Hidden -PassThru -RedirectStandardOutput "logs\$s.log" -RedirectStandardError "logs\$s-erreurs.log"
    Add-Content logs\pids.txt $p.Id
    if ($s -eq 'discovery-service') { Wait-Url 'http://localhost:8761' 120 | Out-Null }
}

Write-Host '4/4  Angular...'
$p = Start-Process cmd.exe -ArgumentList '/c', 'npm start' -WorkingDirectory frontend -WindowStyle Hidden -PassThru -RedirectStandardOutput 'logs\angular.log' -RedirectStandardError 'logs\angular-erreurs.log'
Add-Content logs\pids.txt $p.Id

foreach ($u in 'localhost:8084', 'localhost:8085', 'localhost:8081', 'localhost:8082', 'localhost:9999', '127.0.0.1:8083', 'localhost:4200') {
    if (-not (Wait-Url "http://$u" 180)) { Write-Host "$u ne répond pas : regarder le dossier logs." -ForegroundColor Red; exit 1 }
}
Write-Host 'Prêt : http://localhost:4200 (client1, client2 ou conseiller1, mot de passe demo1234)' -ForegroundColor Green
Write-Host 'Eureka peut demander encore 30 secondes. Bot Telegram : telegram-bot\demarrer.ps1. Arrêt : arreter.ps1'
