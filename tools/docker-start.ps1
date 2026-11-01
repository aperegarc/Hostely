# Arranca Docker Desktop en Windows cuando falla con
#   "listening on unix://...: remove ...: The file cannot be accessed by the system"
# En algunas compilaciones de Windows los sockets que deja Docker al cerrarse no se pueden borrar
# y el siguiente arranque se rompe. Este script aparta esas carpetas (Docker las vuelve a crear)
# y espera a que el motor responda.
#
# Uso: powershell -ExecutionPolicy Bypass -File tools\docker-start.ps1

$ErrorActionPreference = "Stop"
$stamp = Get-Date -Format "yyyyMMddHHmmss"
$folders = @("$env:LOCALAPPDATA\Docker\run", "$env:LOCALAPPDATA\docker-secrets-engine")

$running = Get-Process -Name "Docker Desktop" -ErrorAction SilentlyContinue
if ($running) {
    Write-Host "Docker Desktop ya está abierto. Ciérralo (icono > Quit) y vuelve a lanzar este script si da error."
}

foreach ($folder in $folders) {
    if (-not (Test-Path -LiteralPath $folder)) { continue }
    $sockets = Get-ChildItem -LiteralPath $folder -Force -ErrorAction SilentlyContinue |
        Where-Object { $_.Attributes -band [IO.FileAttributes]::ReparsePoint }
    if ($sockets -and -not $running) {
        Rename-Item -LiteralPath $folder -NewName ((Split-Path $folder -Leaf) + ".old-$stamp")
        Write-Host "Apartada $folder (sockets viejos)"
    }
}

# Las carpetas apartadas de otros días ya no hacen falta; si Windows no deja borrarlas, se quedan.
Get-ChildItem "$env:LOCALAPPDATA\Docker", $env:LOCALAPPDATA -Directory -Filter "*.old-*" -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -match '^(run|docker-secrets-engine)\.old-' -and $_.Name -notmatch $stamp } |
    ForEach-Object { Remove-Item -LiteralPath $_.FullName -Recurse -Force -ErrorAction SilentlyContinue }

if (-not $running) {
    Start-Process "C:\Program Files\Docker\Docker\Docker Desktop.exe"
}
Write-Host "Esperando al motor de Docker..."
$deadline = (Get-Date).AddMinutes(3)
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 5
    $job = Start-Job { docker version --format '{{.Server.Version}}' 2>$null }
    if (Wait-Job $job -Timeout 8) {
        $version = Receive-Job $job
        Remove-Job $job -Force
        if ($version) {
            Write-Host "Docker $version listo."
            exit 0
        }
    } else {
        Remove-Job $job -Force
    }
}
Write-Host "Docker no ha arrancado en 3 minutos. Mira el aviso de Docker Desktop."
exit 1
