@echo off
cd /d %~dp0my-project-backend
set "JAVA_HOME=C:\Program Files\Zulu\zulu-17"
echo [BBS Backend] starting on port 8080 ...
"D:\JetBrains\IntelliJ IDEA 2026.1.1\plugins\maven\lib\maven3\bin\mvn.cmd" spring-boot:run
pause
