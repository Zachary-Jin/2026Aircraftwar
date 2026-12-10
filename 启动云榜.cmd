@echo off
setlocal
"%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe" -NoProfile -File "%~dp0scripts\start-cloud.ps1"
set "cloud_exit=%errorlevel%"
pause
exit /b %cloud_exit%
