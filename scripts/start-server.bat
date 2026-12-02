@echo off
chcp 65001 >nul
title Start Server
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0server.ps1" -Action start
echo.
pause
