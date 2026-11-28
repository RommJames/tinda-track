@echo off
rem Builds TindaTrack.jar using the JDK (no Maven or IDE needed).
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build\classes
javac -source 8 -target 8 -nowarn -encoding UTF-8 -d build\classes -sourcepath src\main\java src\main\java\tindatrack\Main.java
if errorlevel 1 goto fail
echo Main-Class: tindatrack.Main> build\manifest.txt
jar cfm TindaTrack.jar build\manifest.txt -C build\classes .
if errorlevel 1 goto fail
echo.
echo Build complete: TindaTrack.jar
echo Run it with run.bat or by double-clicking TindaTrack.jar
pause
exit /b 0
:fail
echo.
echo Build failed. Make sure Java JDK 8 or newer is installed and javac is on your PATH.
pause
exit /b 1
