@echo off
rem Build the Android debug APK for the demo app.
rem Usage: build-apk.bat [apiBase]
rem   - no argument: auto-detect this PC's LAN IPv4 and use http://<ip>:8080
rem   - with argument: use it as the API base, e.g. build-apk.bat http://192.168.43.5:8080
rem Requires: JDK 21 (Capacitor 7), node deps in web\ and mobile\, local Gradle 8.13.
chcp 65001 >nul
setlocal
set "JAVA_HOME=D:\Dev\Java\jdk-21.0.13.1+2"
set "GRADLE=D:\Dev\Android\gradle\gradle-8.13\bin\gradle.bat"
set "ROOT=%~dp0.."
set "API_BASE=%~1"

if "%API_BASE%"=="" (
  echo [detect] looking for LAN IPv4 ...
  for /f "usebackq delims=" %%i in (`powershell -NoProfile -Command "(Get-NetIPAddress -AddressFamily IPv4 ^| Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' -and $_.InterfaceAlias -notlike '*Loopback*' } ^| Sort-Object -Property SkipAsSource ^| Select-Object -First 1).IPAddress"`) do set "LANIP=%%i"
  if not "%LANIP%"=="" set "API_BASE=http://%LANIP%:8080"
)

if "%API_BASE%"=="" (
  echo [error] cannot detect LAN IP, please pass one: build-apk.bat http://192.168.43.5:8080
  goto :fail
)

set "VITE_API_BASE=%API_BASE%"
echo [1/3] build web assets, API base = %API_BASE%
pushd "%ROOT%\web"
call npm run build
if errorlevel 1 goto :fail
popd

echo [2/3] sync assets into android project
pushd "%ROOT%\mobile"
call npx cap sync android
if errorlevel 1 goto :fail
popd

echo [3/3] assemble debug APK
pushd "%ROOT%\mobile\android"
call "%GRADLE%" assembleDebug --no-daemon -q
if errorlevel 1 goto :fail
copy /y "app\build\outputs\apk\debug\app-debug.apk" "%ROOT%\..\二手交易平台.apk" >nul
popd

echo [done] APK: %ROOT%\..\二手交易平台.apk
echo [tip] app has a "server address" page: Me - server address, no need to rebuild after IP changes.
exit /b 0

:fail
echo [fail] build aborted
exit /b 1
