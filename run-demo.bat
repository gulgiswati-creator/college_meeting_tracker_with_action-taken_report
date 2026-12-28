@echo off
title College Meeting Tracker (Zero-Setup Mode - Port 8082)
cd /d "%~dp0"

echo ============================================================
echo   College Meeting Tracker - GSSSIETW, Mysuru (CSE)
echo   Zero-Setup Persistent Database Mode ^| Port: 8082
echo   Data saved in: .\data\college_meeting_tracker_v4.mv.db
echo ============================================================
echo.

if not exist "pom.xml" (
    echo ERROR: pom.xml not found!
    echo Please RIGHT-CLICK College_Meeting_Tracker_v4.zip and click "Extract All" first.
    echo Do NOT double-click run-demo.bat inside the ZIP window.
    pause
    exit /b 1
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

echo Java version:
java -version
echo.
echo Starting College Meeting Tracker...
echo (First run takes 30-60 seconds to download libraries. Please wait!)
echo Browser will open automatically once http://localhost:8082 is ready.
echo.

start "" /b powershell -NoProfile -Command "for($i=0;$i -lt 90;$i++){try{$r=Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 http://localhost:8082/;if($r.StatusCode -eq 200){Start-Process 'http://localhost:8082';break}}catch{};Start-Sleep -Seconds 2}"

call mvn spring-boot:run -Pdemo
echo.
echo Application stopped.
pause
