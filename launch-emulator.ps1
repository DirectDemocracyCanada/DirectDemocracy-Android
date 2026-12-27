$ErrorActionPreference = "SilentlyContinue"
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
$emulator = "$sdk\emulator\emulator.exe"
$adb = "$sdk\platform-tools\adb.exe"
$apk = Join-Path $PSScriptRoot "app\build\outputs\apk\debug\app-debug.apk"

Write-Host "Starting DirectDemocracy_Pixel emulator..." -ForegroundColor Cyan
Start-Process -FilePath $emulator -ArgumentList "-avd", "DirectDemocracy_Pixel"

Write-Host "Waiting for Android to boot..." -ForegroundColor Yellow
& $adb wait-for-device
while ((& $adb shell getprop sys.boot_completed).Trim() -ne "1") {
    Start-Sleep -Seconds 2
}
Start-Sleep -Seconds 2

if (Test-Path $apk) {
    Write-Host "Installing DirectDemocracy v1.0.0 APK..." -ForegroundColor Cyan
    & $adb install -r $apk
}

Write-Host "Launching DirectDemocracy..." -ForegroundColor Green
& $adb shell am start -n "ca.directdemocracycanada.android/.MainActivity"
