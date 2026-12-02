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

.\mvnw.cmd spring-boot:run
