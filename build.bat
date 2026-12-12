@echo off
cd /d "%~dp0"
echo === Pulse Visuals 1.21.11: build ===

where java >nul 2>nul
if errorlevel 1 goto nojava

call gradlew.bat build
if errorlevel 1 goto fail

set MODS=%APPDATA%\.minecraft\mods
if not exist "%MODS%" mkdir "%MODS%"
copy /y "build\libs\pulse-visuals-1.0.0.jar" "%MODS%\"

if not exist "%MODS%\fabric-api-0.141.7+1.21.11.jar" curl -L -o "%MODS%\fabric-api-0.141.7+1.21.11.jar" "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.141.7+1.21.11/fabric-api-0.141.7+1.21.11.jar"

echo.
echo DONE. Mod and Fabric API are in: %MODS%
echo Jar is also here: %~dp0build\libs\pulse-visuals-1.0.0.jar
echo If your launcher uses another game folder, copy both jars to its mods folder.
pause
exit /b 0

:nojava
echo Java not found. Install JDK 21 from https://adoptium.net and run again.
pause
exit /b 1

:fail
echo BUILD FAILED. Send the error text above to Claude.
pause
exit /b 1
