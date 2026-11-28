@echo off
setlocal EnableExtensions
set "PROJECT_DIR=%~dp0"
set "GRADLE_VERSION=9.8.2"
for /f "tokens=3" %%v in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr /c:"java.specification.version"') do set "JAVA_MAJOR=%%v"
if not defined JAVA_MAJOR (echo Java 25+ is required.& exit /b 1)
if %JAVA_MAJOR% LSS 25 (echo Java 25+ is required. Found Java %JAVA_MAJOR%.& exit /b 1)
set "GRADLE_BIN="
where gradle >nul 2>nul
if %ERRORLEVEL% EQU 0 (
 for /f "tokens=2" %%v in ('gradle --version ^| findstr /r /c:"^Gradle "') do set "INSTALLED_GRADLE=%%v"
 if "%INSTALLED_GRADLE%"=="%GRADLE_VERSION%" set "GRADLE_BIN=gradle"
)
if not defined GRADLE_BIN (
 set "CACHE_DIR=%LOCALAPPDATA%\AICombatCoach"
 set "GRADLE_BIN=%LOCALAPPDATA%\AICombatCoach\gradle-%GRADLE_VERSION%\bin\gradle.bat"
 if not exist "%GRADLE_BIN%" (
  if not exist "%CACHE_DIR%" mkdir "%CACHE_DIR%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%CACHE_DIR%\gradle.zip'; Expand-Archive -LiteralPath '%CACHE_DIR%\gradle.zip' -DestinationPath '%CACHE_DIR%' -Force; Remove-Item '%CACHE_DIR%\gradle.zip'"
  if errorlevel 1 exit /b 1
 )
)
call "%GRADLE_BIN%" -p "%PROJECT_DIR%" clean build --no-daemon
if errorlevel 1 exit /b %ERRORLEVEL%
echo Build successful. JAR files are in build\libs.
endlocal
