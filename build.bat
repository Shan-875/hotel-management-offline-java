@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
echo Compiling GrandStay HMS - Offline Java Edition (Java 8)...
javac -encoding UTF-8 -d out ^
  src\com\hotel\common\*.java ^
  src\com\hotel\offline\*.java
if errorlevel 1 (
  echo [ERROR] Compilation failed.
  exit /b 1
)
echo [OK] Build complete! Classes output to out\
