@echo off
setlocal
cd /d "%~dp0"
if not exist out\com\hotel\offline\HotelOfflineApp.class (
  call build.bat
  if errorlevel 1 exit /b 1
)
echo Launching GrandStay HMS Offline Java Swing Desktop App...
start "" javaw -cp out com.hotel.offline.HotelOfflineApp
