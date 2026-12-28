@echo off
call "%~dp0start-mysql.bat"
if not exist "%~dp0..\backend\target\smt-mes-backend-1.0.0.jar" (
  call "%~dp0build-backend.bat"
)
if not exist "%~dp0..\backend\logs" mkdir "%~dp0..\backend\logs"
start "smt-backend" /min /d "%~dp0..\backend" cmd /c "java -jar target\smt-mes-backend-1.0.0.jar > logs\backend.out.log 2>&1"
timeout /t 8 /nobreak >nul
echo [OK] Backend started: http://127.0.0.1:8090
