@echo off
cd /d E:\iot-project\smt-mes\backend
call E:\iot-project\tools\maven\bin\mvn.cmd -DskipTests package
echo [OK] Backend jar: E:\iot-project\smt-mes\backend\target\smt-mes-backend-1.0.0.jar
