@echo off
rem Build the Android debug APK for the demo app.
rem Usage: build-apk.bat [apiBase]
rem   - no argument: auto-detect this PC's LAN IPv4 and use http://<ip>:8080
rem   - with argument: use it, e.g. build-apk.bat http://192.168.43.5:8080
rem Requires: JDK 21 (Capacitor 7), node deps in web\ and mobile\, local Gradle 8.13.
chcp 65001 >nul
setlocal
set "JAVA_HOME=D:\Dev\Java\jdk-21.0.13.1+2"
set "GRADLE=D:\Dev\Android\gradle\gradle-8.13\bin\gradle.bat"
set "ROOT=%~dp0.."
set "API_BASE=%~1"

if not "%API_BASE%"=="" goto :have_base
echo [detect] looking for LAN IPv4 ...
for /f "usebackq delims=" %%i in (`powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0lan-ip.ps1"`) do set "LANIP=%%i"
if not "%LANIP%"=="" set "API_BASE=http://%LANIP%:8080"
:have_base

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

echo [done] APK written to %ROOT%\..\二手交易平台.apk
echo [tip] app has Me - Server address, so a changed IP does not need a rebuild.
exit /b 0

:fail
echo [fail] build aborted
exit /b 1
