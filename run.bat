@echo off
setlocal
cd /d "%~dp0"
chcp 65001 <nul >nul
call gradlew.bat installDist --quiet <nul
if errorlevel 1 exit /b 1
call "build\install\TaskVar7\bin\TaskVar7.bat"
