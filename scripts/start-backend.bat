@echo off
call E:\iot-project\smt-mes\scripts\start-mysql.bat
if not exist E:\iot-project\smt-mes\backend\target\smt-mes-backend-1.0.0.jar (
  call E:\iot-project\smt-mes\scripts\build-backend.bat
)
start "smt-backend" /min cmd /c "cd /d E:\iot-project\smt-mes\backend && java -jar target\smt-mes-backend-1.0.0.jar > logs\backend.out.log 2>&1"
timeout /t 8 /nobreak >nul
echo [OK] Backend started: http://127.0.0.1:8090
