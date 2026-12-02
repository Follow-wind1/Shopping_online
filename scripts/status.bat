@echo off
chcp 65001 >nul
title Server Status
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0server.ps1" -Action status
echo.
pause
