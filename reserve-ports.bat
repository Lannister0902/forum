@echo off
title BBS Port Reservation

net session >nul 2>&1
if not %errorlevel%==0 (
    echo Administrator privileges required, requesting elevation...
    powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    exit /b
)

set LOG=%~dp0reserve-ports.log
echo [%date% %time%] Reserving TCP ports > "%LOG%"
echo NOTE: ports currently in use cannot be reserved. >> "%LOG%"

echo [1] temporarily stopping MySQL80 to free 3306 ... >> "%LOG%"
net stop MySQL80 >> "%LOG%" 2>&1

for %%P in (3306 6379 5672 15672 9000 9090 8099 7890 7891) do (
    netsh int ipv4 add excludedportrange protocol=tcp startport=%%P numberofports=1 store=persistent >nul 2>&1
)

echo [2] restarting MySQL80 ... >> "%LOG%"
net start MySQL80 >> "%LOG%" 2>&1

echo. >> "%LOG%"
echo === final status (verified against exclusion table) === >> "%LOG%"
for %%P in (3306 6379 5672 15672 9000 9090 8099 7890 7891) do (
    netsh int ipv4 show excludedportrange protocol=tcp | findstr /c:"%%P " >nul
    if errorlevel 1 (
        echo   %%P : NOT RESERVED ^(port still in use by another app?^) >> "%LOG%"
    ) else (
        echo   %%P : OK >> "%LOG%"
    )
)

echo. >> "%LOG%"
echo === exclusion table === >> "%LOG%"
netsh int ipv4 show excludedportrange protocol=tcp >> "%LOG%" 2>&1

echo Done. See reserve-ports.log
timeout /t 6 >nul
