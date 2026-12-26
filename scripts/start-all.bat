@echo off
call E:\iot-project\smt-mes\scripts\start-mysql.bat
call E:\iot-project\smt-mes\scripts\start-backend.bat
call E:\iot-project\smt-mes\scripts\start-web.bat
start http://localhost:5173
echo [OK] All started.
