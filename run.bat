@echo off
REM ==========================================================
REM  Student Management System - build & run script (Windows)
REM  Usage: double-click this file, or run:  run.bat
REM ==========================================================
setlocal enabledelayedexpansion

set "ROOT=%~dp0"
cd /d "%ROOT%"

set "SRC=src"
set "OUT=out"
set "CP=%OUT%;lib\*"

if not exist "%OUT%" mkdir "%OUT%"

REM Collect every .java file into an argument file for javac.
REM NOTE: javac argfiles treat "\" as an escape character, so paths are
REM converted to forward slashes before being written.
if exist sources.txt del sources.txt
for /r "%SRC%" %%F in (*.java) do (
    set "P=%%F"
    echo "!P:\=/!"
)>> sources.txt

echo [1/3] Compiling...
javac -encoding UTF-8 -cp "lib\*" -d "%OUT%" @sources.txt
if errorlevel 1 (
    echo.
    echo *** COMPILATION FAILED - see the errors above ***
    pause
    exit /b 1
)

echo [2/3] Copying resources...
REM javac does not copy non-Java files; DBConnection loads db.properties from the classpath
if exist "%SRC%\sms\database\db.properties" (
    if not exist "%OUT%\sms\database" mkdir "%OUT%\sms\database"
    copy /y "%SRC%\sms\database\db.properties" "%OUT%\sms\database\db.properties" >nul
)

echo [3/3] Starting application...
java "--enable-native-access=ALL-UNNAMED" "-Dfile.encoding=UTF-8" -cp "%CP%" sms.Main
pause
