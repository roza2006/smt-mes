@echo off
start "smt-web" /min cmd /c "cd /d E:\iot-project\smt-mes\web && npm.cmd run dev > logs\web.out.log 2>&1"
timeout /t 5 /nobreak >nul
echo [OK] Web started: http://localhost:5173
