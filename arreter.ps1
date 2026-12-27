# Arrête ce que demarrer.ps1 a lancé. Les données sont conservées.
Set-Location $PSScriptRoot
if (Test-Path logs\pids.txt) {
    foreach ($id in Get-Content logs\pids.txt) {
        if (Get-Process -Id $id -ErrorAction SilentlyContinue | Where-Object { $_.ProcessName -in 'java', 'cmd' }) { taskkill /F /T /PID $id | Out-Null }
    }
    Remove-Item logs\pids.txt
}
docker compose stop
Write-Host 'Projet arrêté.'
