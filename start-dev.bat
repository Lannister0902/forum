@echo off
title BBS One-Click Start

echo ============================================
echo  [1/5] MySQL service on host (port 3306)
echo ============================================
sc query MySQL80 | find "RUNNING" >nul
if %errorlevel%==0 (
    echo   MySQL80 already running, skip
) else (
    echo   Starting MySQL80 ...
    net start MySQL80 >nul 2>&1
    if %errorlevel%==0 (echo   started OK) else (echo   [WARN] failed, run this script as Administrator)
)

echo ============================================
echo  [2/5] WSL Docker + containers (AI gateway self-heal)
echo ============================================
wsl -u root -e bash -c "docker info >/dev/null 2>&1 || service docker start >/dev/null 2>&1; for i in $(seq 1 15); do docker info >/dev/null 2>&1 && break; sleep 1; done; docker start redis rabbitmq minio maxkb >/dev/null 2>&1; sleep 8; if ! ss -tln | grep -q ':8099'; then echo '  AI gateway port missing, rebuilding maxkb ...'; PG=$(docker inspect maxkb --format '{{range .Mounts}}{{if eq .Destination \"/var/lib/postgresql/data\"}}{{.Name}}{{end}}{{end}}' 2>/dev/null); docker rm -f maxkb >/dev/null 2>&1; docker run -d --name maxkb --restart always -p 8099:8080 -v /root/.maxkb:/opt/maxkb ${PG:+-v $PG:/var/lib/postgresql/data} registry.fit2cloud.com/maxkb/maxkb >/dev/null; sleep 12; ss -tln | grep -q ':8099' && echo '  AI gateway rebuilt OK' || echo '  [WARN] AI gateway still down, check MaxKB admin'; fi; echo '--- containers:'; docker ps --format '{{.Names}}\t{{.Status}}'; ss -tln | grep -q ':6379' && echo '  Redis 6379 OK'; ss -tln | grep -q ':5672' && echo '  RabbitMQ 5672 OK'; ss -tln | grep -q ':9000' && echo '  MinIO 9000 OK'; ss -tln | grep -q ':8099' && echo '  AI gateway(maxkb) 8099 OK' || echo '  [INFO] AI gateway down, chat unavailable, rest fine'"

echo ============================================
echo  [3/5] WSL keep-alive (minimized, do not close)
echo ============================================
echo   WSL shuts down when idle and kills containers.
echo   This minimized window keeps WSL alive.
start /min "WSL-KeepAlive" wsl -u root -e bash -c "while true; do sleep 60; done"

echo ============================================
echo  [4/5] Backend (new window, port 8080)
echo ============================================
start "BBS-Backend" "%~dp0run-backend.bat"

echo ============================================
echo  [5/5] Frontend (new window, port 5173)
echo ============================================
start "BBS-Frontend" /D "%~dp0my-project-frontend" cmd /k npm run dev

echo.
echo ============================================
echo  All start commands issued.
echo  Wait for "Started MyProjectBackendApplication":
echo ============================================
echo   Frontend    http://localhost:5173
echo   Swagger     http://localhost:8080/swagger-ui/index.html
echo   RabbitMQ    http://localhost:15672  (admin/admin)
echo   MinIO       http://localhost:9090   (minio/password)
echo   MaxKB       http://localhost:8099   (AI gateway)
echo.
pause
