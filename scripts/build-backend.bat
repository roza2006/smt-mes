@echo off
cd /d "%~dp0..\backend"
set "MVN=%~dp0..\..\tools\maven\bin\mvn.cmd"
if not exist "%MVN%" set "MVN=mvn.cmd"
call "%MVN%" -DskipTests package
echo [OK] Backend jar: %~dp0..\backend\target\smt-mes-backend-1.0.0.jar
