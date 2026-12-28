@echo off
if not exist "%~dp0..\web\logs" mkdir "%~dp0..\web\logs"
start "smt-web" /min /d "%~dp0..\web" cmd /c "npm.cmd run dev > logs\web.out.log 2>&1"
timeout /t 5 /nobreak >nul
echo [OK] Web started: http://localhost:5180
