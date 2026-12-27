# Démarre le bot Telegram. Le token est demandé sans être affiché ni enregistré.
$secret = Read-Host "Token donné par @BotFather" -AsSecureString
$env:TELEGRAM_BOT_TOKEN = [Net.NetworkCredential]::new('', $secret).Password.Trim()
Set-Location "$PSScriptRoot\.."
try { java -jar telegram-bot\target\telegram-bot-1.0.0.jar } finally { Remove-Item Env:TELEGRAM_BOT_TOKEN }
