@echo off
cd /d "%~dp0"
if not exist TindaTrack.jar call build.bat
java -jar TindaTrack.jar
if errorlevel 1 (
  echo.
  echo TindaTrack could not start. Your Java version:
  java -version
  pause
)
