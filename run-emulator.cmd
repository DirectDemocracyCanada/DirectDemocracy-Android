@echo off
setlocal
set ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk
set ANDROID_SDK_ROOT=%LOCALAPPDATA%\Android\Sdk
set ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe
set APK=%~dp0app\build\outputs\apk\debug\app-debug.apk

echo Starting DirectDemocracy Pixel 6 Android Emulator...
start "" "%LOCALAPPDATA%\Android\Sdk\emulator\emulator.exe" -avd DirectDemocracy_Pixel -no-snapshot-load -netdelay none -netspeed full

echo Waiting for Android to boot...
"%ADB%" wait-for-device
:waitboot
for /f "delims=" %%i in ('"%ADB%" shell getprop sys.boot_completed 2^>nul') do set BOOT=%%i
if not "%BOOT%"=="1" (
    timeout /t 2 /nobreak >nul
    goto waitboot
)

if exist "%APK%" (
    echo Installing latest DirectDemocracy APK...
    "%ADB%" install -r "%APK%"
)

echo Launching DirectDemocracy...
"%ADB%" shell am start -n ca.directdemocracycanada.android/.MainActivity
echo Done! You can close this console window.
timeout /t 3 /nobreak >nul
