Set-Location $PSScriptRoot

$msJdk = Get-ChildItem "C:\Program Files\Microsoft" -Filter "jdk-17*" -ErrorAction SilentlyContinue | Select-Object -First 1
$adoptiumJdk = Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Filter "jdk-17*" -ErrorAction SilentlyContinue | Select-Object -First 1

if ($msJdk) {
    $env:JAVA_HOME = $msJdk.FullName
} elseif ($adoptiumJdk) {
    $env:JAVA_HOME = $adoptiumJdk.FullName
} elseif (Test-Path "C:\Program Files\Android\Android Studio\jbr") {
    $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
}

$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Write-Host "Utilizzo JAVA_HOME: $env:JAVA_HOME"

.\gradlew.bat --stop
Remove-Item -Path "app\build" -Recurse -Force -ErrorAction SilentlyContinue
.\gradlew.bat assembleDebug --no-daemon

if (Test-Path "app\build\outputs\apk\debug\app-debug.apk") {
    Copy-Item -Path "app\build\outputs\apk\debug\app-debug.apk" -Destination "Koradest-v1.0.0-debug.apk" -Force
    Write-Host "APK Debug salvato con successo in: Koradest-v1.0.0-debug.apk"
}
