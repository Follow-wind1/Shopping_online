@echo off
chcp 65001 >nul
title Smoke Test - 2nd-hand Trade Platform
cd /d "%~dp0.."

echo ==========================================
echo  Interface smoke test (black box, 27 checks)
echo  Target: %*
echo ==========================================
echo.

python scripts\smoke.py --html reports\smoke-report.html %*
set RC=%ERRORLEVEL%

echo.
if "%RC%"=="0" (
  echo [OK] all checks passed.
) else (
  echo [FAIL] some checks failed, see the report.
)
echo Report: reports\smoke-report.html
start "" "reports\smoke-report.html"

echo.
pause
