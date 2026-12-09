@echo off
rem One-click start: MySQL -> backend services -> web dev server -> print URLs.
rem Keep this file ASCII-only (Chinese inside .bat breaks on GBK console).
rem Set NO_PAUSE=1 to skip the final pause (for scripted runs).
chcp 65001 >nul
setlocal
set "ROOT=%~dp0.."
set "SCRIPTS=%~dp0"

echo ===== [1/3] MySQL =====
for /f "usebackq delims=" %%s in (`powershell -NoProfile -Command "(Get-Service MySQL80).Status"`) do set "MYSQL_STATE=%%s"
if /i "%MYSQL_STATE%"=="RUNNING" (
  echo   MySQL80 already running
) else (
  echo   MySQL80 state=%MYSQL_STATE%, trying to start ...
  net start MySQL80 >nul 2>&1
  if errorlevel 1 echo   [warn] cannot start MySQL80, please start it in services.msc
)

echo ===== [2/3] backend services =====
powershell -NoProfile -ExecutionPolicy Bypass -File "%SCRIPTS%server.ps1" start

echo ===== [3/3] web dev server (optional) =====
if exist "%ROOT%\web\node_modules" (
  powershell -NoProfile -Command "if (Get-NetTCPConnection -LocalPort 5173 -State Listen -ErrorAction SilentlyContinue) { 'vite already running' } else { 'starting vite' }" | findstr /c:"already" >nul
  if errorlevel 1 start "web-dev" cmd /c "cd /d ""%ROOT%\web"" && npm run dev"
)

echo.
echo ===== ready =====
for /f "usebackq delims=" %%i in (`powershell -NoProfile -ExecutionPolicy Bypass -File "%SCRIPTS%lan-ip.ps1"`) do set "LANIP=%%i"
echo   PC browser : http://127.0.0.1:5173
echo   this PC IP : %LANIP%
echo   phone / APK: http://%LANIP%:8080
echo.
echo   Phone must join the same Wi-Fi / hotspot as this PC.
echo   If the app cannot connect: open app - Me - Server address, set http://%LANIP%:8080
echo.
if not "%NO_PAUSE%"=="1" pause
