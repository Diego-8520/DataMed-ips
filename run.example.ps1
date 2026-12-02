# Plantilla de arranque local en PowerShell.
# 1. Copie este archivo como run.ps1 (run.ps1 está en .gitignore y no se sube al repositorio).
# 2. Reemplace los valores de ejemplo por los suyos.
# 3. Ejecute: .\run.ps1

# Obligatorio: clave para firmar los JWT (mínimo 32 caracteres).
$env:JWT_SECRET = "reemplace-por-una-clave-larga-y-aleatoria-de-32+"

# Contraseñas de Supabase y Redis Cloud (el host y el usuario ya vienen en application.yaml).
$env:DB_PASSWORD = "<contraseña de Supabase>"
$env:REDIS_PASSWORD = "<contraseña de Redis Cloud>"

# Opcional: para usar PostgreSQL y Redis locales de docker-compose.yml en su lugar.
# $env:DB_URL = "jdbc:postgresql://localhost:5432/datamed"
# $env:DB_USER = "datamed"
# $env:DB_PASSWORD = "datamed"
# $env:REDIS_HOST = "localhost"
# $env:REDIS_PORT = "6379"
# $env:REDIS_USER = ""
# $env:REDIS_PASSWORD = ""
# $env:RABBITMQ_HOST = "localhost"

# Tareas programadas: cron (por defecto), fixed-delay o fixed-rate.
# $env:MEDIAMED_IPS_SCHEDULER_MODE = "cron"
# $env:MEDIAMED_IPS_CRON = "0 0 6 * * *"

# --- Validación: no arrancar si falta una variable obligatoria ---
# En PowerShell, asignar "" a $env:X elimina la variable, así que vacía = no definida.
$obligatorias = @("JWT_SECRET", "DB_PASSWORD")
# REDIS_PASSWORD solo es obligatoria con Redis Cloud (cuando REDIS_HOST no es localhost).
if ($env:REDIS_HOST -ne "localhost") { $obligatorias += "REDIS_PASSWORD" }

$faltantes = @()
foreach ($nombre in $obligatorias) {
    $valor = [Environment]::GetEnvironmentVariable($nombre)
    if ([string]::IsNullOrEmpty($valor)) {
        $faltantes += "$nombre (no definida)"
    } elseif ($valor -match "^<.*>$" -or $valor -like "reemplace-*") {
        $faltantes += "$nombre (todavía tiene el valor de ejemplo)"
    }
}
if ($env:JWT_SECRET -and $env:JWT_SECRET.Length -lt 32) {
    $faltantes += "JWT_SECRET (debe tener al menos 32 caracteres)"
}
if ($faltantes.Count -gt 0) {
    Write-Host "Revise run.ps1. Variables con problemas:" -ForegroundColor Red
    $faltantes | ForEach-Object { Write-Host "  - $_" -ForegroundColor Red }
    exit 1
}

.\mvnw.cmd spring-boot:run
