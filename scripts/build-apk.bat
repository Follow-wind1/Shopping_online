@echo off
rem Build the Android debug APK for the demo app.
rem Usage: build-apk.bat [apiBase]   default http://10.111.188.97:8080
rem Requires: JDK 21 (Capacitor 7), Node deps installed in web\ and mobile\, local Gradle 8.13.
chcp 65001 >nul
setlocal
set "JAVA_HOME=D:\Dev\Java\jdk-21.0.13.1+2"
set "GRADLE=D:\Dev\Android\gradle\gradle-8.13\bin\gradle.bat"
set "ROOT=%~dp0.."
set "API_BASE=%~1"
if "%API_BASE%"=="" set "API_BASE=http://10.111.188.97:8080"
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

echo [3/3] gradle assembleDebug
pushd "%ROOT%\mobile\android"
call "%GRADLE%" assembleDebug --no-daemon -q
if errorlevel 1 goto :fail
popd

echo Done.
echo APK  : %ROOT%\mobile\android\app\build\outputs\apk\debug\app-debug.apk
echo adb  : adb install -r "%ROOT%\mobile\android\app\build\outputs\apk\debug\app-debug.apk"
exit /b 0

:fail
echo Build failed.
exit /b 1
