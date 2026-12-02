# Plantilla de arranque local en PowerShell.
# 1. Copie este archivo como run.ps1 (run.ps1 está en .gitignore y no se sube al repositorio).
# 2. Reemplace los valores de ejemplo por los suyos.
# 3. Ejecute: .\run.ps1

# Obligatorio: clave para firmar los JWT (mínimo 32 caracteres).
$env:JWT_SECRET = "reemplace-por-una-clave-larga-y-aleatoria-de-32+"

# Opcional: sin estas variables se usan los servicios locales de docker-compose.yml.
# $env:DB_URL = "jdbc:postgresql://<host>:5432/postgres?sslmode=require"
# $env:DB_USER = "<usuario>"
# $env:DB_PASSWORD = "<contraseña>"
# $env:REDIS_HOST = "<host>"
# $env:REDIS_PORT = "<puerto>"
# $env:REDIS_USER = "default"
# $env:REDIS_PASSWORD = "<contraseña>"
# $env:RABBITMQ_HOST = "localhost"

# Tareas programadas: cron (por defecto), fixed-delay o fixed-rate.
# $env:MEDIAMED_IPS_SCHEDULER_MODE = "cron"
# $env:MEDIAMED_IPS_CRON = "0 0 6 * * *"

.\mvnw.cmd spring-boot:run
