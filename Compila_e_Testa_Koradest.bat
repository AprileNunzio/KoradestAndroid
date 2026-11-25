@echo off
chcp 65001 >nul
color 0B
title Koradest - Compilazione e Test Automatico

set "JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.21.102-hotspot"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "PRJ_DIR=D:\Google Drive (aprilenunzio88@gmail.com)\03_NunzioTech\Software_Creati_Da_Me\Koradest-APK"
set "ADB=C:\Users\april\AppData\Local\Android\Sdk\platform-tools\adb.exe"
set "EMU=C:\Users\april\AppData\Local\Android\Sdk\emulator\emulator.exe"
set "APK=%PRJ_DIR%\Koradest-v1.0.0-debug.apk"
set "PKG=com.nunziotech.koradest.debug"
set "ACT=com.nunziotech.koradest.MainActivity"
set "SCRCPY=C:\Users\april\AppData\Local\Microsoft\WinGet\Packages\Genymobile.scrcpy_Microsoft.Winget.Source_8wekyb3d8bbwe\scrcpy-win64-v5.0.1\scrcpy.exe"

echo ===================================================
echo     KORADEST - COMPILAZIONE GRADLE E TEST RUNNER
echo ===================================================
echo.

echo [1/5] Compilazione APK Debug con Gradle...
cd /d "%PRJ_DIR%"
call gradlew.bat assembleDebug
if %ERRORLEVEL% NEQ 0 (
    color 0C
    echo.
    echo [ERRORE] La compilazione di Koradest e fallita.
    pause
    exit /b %ERRORLEVEL%
)

copy /y "%PRJ_DIR%\app\build\outputs\apk\debug\app-debug.apk" "%APK%" >nul 2>&1
echo [OK] APK salvato in %APK%
echo.

"%ADB%" get-state >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [2/5] Avvio emulatore Pixel_10_Pro_XL in corso...
    start "" "%EMU%" -avd Pixel_10_Pro_XL
) else (
    echo [2/5] Emulatore gia connesso e attivo!
)

echo [3/5] In attesa del boot di Android...
"%ADB%" wait-for-device

:ATTESA_BOOT
for /f "tokens=*" %%i in ('"%ADB%" shell getprop sys.boot_completed 2^>nul') do set BOOT_STATUS=%%i
if not "%BOOT_STATUS%"=="1" (
    timeout /t 2 /nobreak >nul
    goto ATTESA_BOOT
)

echo.
echo [4/5] Installazione APK Koradest in corso...
"%ADB%" install -r -d "%APK%"

echo.
echo [5/5] Avvio applicazione Koradest...
"%ADB%" shell am start -n "%PKG%/%ACT%"

tasklist | findstr /i "scrcpy.exe" >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    if exist "%SCRCPY%" (
        echo.
        echo [INFO] Apertura finestra interattiva scrcpy...
        start "" "%SCRCPY%" --always-on-top --window-title "Koradest - Pixel 10 Pro XL"
    )
)

echo.
echo ===================================================
echo       COMPILAZIONE E AVVIO COMPLETATI CON SUCCESSO!
echo ===================================================
echo.
pause
