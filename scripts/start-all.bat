@echo off
call "%~dp0start-mysql.bat"
call "%~dp0start-backend.bat"
call "%~dp0start-web.bat"
start http://localhost:5180
echo [OK] All started.
