@echo off
chcp 65001 >nul
color 0B
title Koradest - Avvio Emulatore e Test APK

set "ADB=C:\Users\april\AppData\Local\Android\Sdk\platform-tools\adb.exe"
set "EMU=C:\Users\april\AppData\Local\Android\Sdk\emulator\emulator.exe"
set "APK=D:\Google Drive (aprilenunzio88@gmail.com)\03_NunzioTech\Software_Creati_Da_Me\Koradest-APK\Koradest-v1.0.0-debug.apk"
set "PKG=com.nunziotech.koradest.debug"
set "ACT=com.nunziotech.koradest.MainActivity"
set "SCRCPY=C:\Users\april\AppData\Local\Microsoft\WinGet\Packages\Genymobile.scrcpy_Microsoft.Winget.Source_8wekyb3d8bbwe\scrcpy-win64-v5.0.1\scrcpy.exe"

echo ===================================================
echo           KORADEST - TEST RUNNER AUTOMATICO
echo ===================================================
echo.

"%ADB%" get-state >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [1/4] Avvio emulatore Pixel_10_Pro_XL in corso...
    start "" "%EMU%" -avd Pixel_10_Pro_XL
) else (
    echo [1/4] Emulatore gia connesso e attivo!
)

echo [2/4] In attesa del boot completo del dispositivo Android...
"%ADB%" wait-for-device

:ATTESA_BOOT
for /f "tokens=*" %%i in ('"%ADB%" shell getprop sys.boot_completed 2^>nul') do set BOOT_STATUS=%%i
if not "%BOOT_STATUS%"=="1" (
    timeout /t 2 /nobreak >nul
    goto ATTESA_BOOT
)

echo.
echo [3/4] Installazione APK Koradest (v1.0.0 Debug)...
"%ADB%" install -r -d "%APK%"

echo.
echo [4/4] Avvio applicazione Koradest...
"%ADB%" shell am start -n "%PKG%/%ACT%"

tasklist | findstr /i "scrcpy.exe" >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    if exist "%SCRCPY%" (
        echo.
        echo [INFO] Apertura finestra video interattiva scrcpy...
        start "" "%SCRCPY%" --always-on-top --window-title "Koradest - Pixel 10 Pro XL"
    )
)

echo.
echo ===================================================
echo        KORADEST AVVIATO CON SUCCESSO SULL'EMULATORE!
echo ===================================================
echo.
pause
