@echo off
setlocal
title Genesis: Garden to Goshen - Builder
cd /d "%~dp0"
if not exist "%~dp0build.ps1" (
  echo build.ps1 was not found next to this file.
  echo Extract the whole ZIP first, then run BUILD.bat again.
  echo.
  pause
  exit /b 1
)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" %*
set "RESULT=%ERRORLEVEL%"
echo.
if not "%RESULT%"=="0" echo Something needs attention. Read the messages above.
pause
exit /b %RESULT%
