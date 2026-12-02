@echo off
chcp 65001 >nul
title Stop Server
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0server.ps1" -Action stop
echo.
pause
