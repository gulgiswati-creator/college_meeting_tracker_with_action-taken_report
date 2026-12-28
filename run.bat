@echo off
setlocal enabledelayedexpansion
title College Meeting Tracker (MySQL - Port 8082)
cd /d "%~dp0"

echo ============================================================
echo   College Meeting Tracker - GSSSIETW, Mysuru (CSE)
echo   Database: MySQL (college_meeting_tracker_v4) ^| Port: 8082
echo ============================================================
echo.

if not exist "pom.xml" (
    echo ERROR: pom.xml not found!
    echo Please RIGHT-CLICK College_Meeting_Tracker_v4.zip and click "Extract All" first.
    echo Do NOT double-click run.bat inside the ZIP window.
    pause
    exit /b 1
)

if exist ".env" (
    for /f "usebackq tokens=1,* delims==" %%A in (".env") do (
        set "%%A=%%B"
    )
)

if "%DB_HOST%"=="" set "DB_HOST=localhost"
if "%DB_PORT%"=="" set "DB_PORT=3306"
if "%DB_NAME%"=="" set "DB_NAME=college_meeting_tracker_v4"
if "%DB_USERNAME%"=="" set "DB_USERNAME=root"

if "%DB_PASSWORD%"=="" (
    echo First-time setup: enter your local MySQL password for user '%DB_USERNAME%'.
    echo It will be saved locally in .env ^(ignored by Git^) so you are not asked again.
    echo.
    set /p DB_PASSWORD=MySQL Password: 
    (
        echo DB_HOST=%DB_HOST%
        echo DB_PORT=%DB_PORT%
        echo DB_NAME=%DB_NAME%
        echo DB_USERNAME=%DB_USERNAME%
        echo DB_PASSWORD=!DB_PASSWORD!
    ) > ".env"
    echo Saved to .env.
    echo.
)

where java >nul 2>nul
if errorlevel 1 (
    echo ERROR: Java 17 or newer is not installed or not in PATH.
    echo Download Java 17 from: https://adoptium.net/
    pause
    exit /b 1
)

where mvn >nul 2>nul
if errorlevel 1 (
    echo ERROR: Maven is not installed or not in PATH.
    echo Install Apache Maven or add Maven's bin folder to Windows PATH.
    pause
    exit /b 1
)

echo Starting College Meeting Tracker...
echo Browser will open automatically once http://localhost:8082 is ready.
echo.

start "" /b powershell -NoProfile -Command "for($i=0;$i -lt 90;$i++){try{$r=Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 http://localhost:8082/;if($r.StatusCode -eq 200){Start-Process 'http://localhost:8082';break}}catch{};Start-Sleep -Seconds 2}"

call mvn spring-boot:run
echo.
echo Application stopped.
pause
