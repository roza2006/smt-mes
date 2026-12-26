@echo off
powershell -NoProfile -Command "Get-NetTCPConnection -LocalPort 8090,5173 -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique | ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }"
echo [OK] Backend and Web stopped. MySQL 3309 kept running; use stop-mysql.bat to stop it.
