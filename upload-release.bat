@echo off
chcp 65001 >nul
title MCphone Gun Terminal - upload to GitHub
cd /d "%~dp0"

echo.
echo   MCphone Gun Terminal - GitHub upload
echo   -----------------------------------
echo   Pushes this folder as a repo, tags v1.0.0, creates a Release.
echo   Needs: git, and a GitHub token with "repo" scope for the Release step.
echo   Put the built jar in this folder first if you want it attached automatically.
echo.

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0upload-release.ps1"

echo.
pause
