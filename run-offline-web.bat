@echo off
setlocal
cd /d "%~dp0"
if not exist out\com\hotel\offline\OfflineJavaWebServer.class (
  call build.bat
  if errorlevel 1 exit /b 1
)
echo =========================================================
echo   GrandStay HMS - OFFLINE JAVA MANUAL ENTRY (LOCALHOST)
echo   URL : http://localhost:8081/
echo   Works 100%% offline (no internet required)
echo =========================================================
java -cp out com.hotel.offline.OfflineJavaWebServer %1
