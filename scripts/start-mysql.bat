@echo off
setlocal
netstat -ano | findstr ":3309 " >nul
if %errorlevel%==0 (
  echo [OK] Project MySQL already running on 3309.
) else (
  echo [START] Project MySQL on 3309...
  start "smt-mysql" /min "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe" --defaults-file="E:\iot-project\smt-mes\mysql\my.ini" --console
  timeout /t 6 /nobreak >nul
)
endlocal
