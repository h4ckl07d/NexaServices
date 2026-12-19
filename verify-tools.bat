@echo off
echo ========================================
echo Tool Installation Verification
echo ========================================
echo.

echo Checking Java...
java --version 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [X] Java not found in PATH
    echo     Install from: https://www.oracle.com/java/technologies/downloads/
) else (
    echo [OK] Java installed
)
echo.

echo Checking Maven...
mvn --version 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [X] Maven not found in PATH
    echo     Install via: choco install maven
    echo     Or download from: https://maven.apache.org/download.cgi
) else (
    echo [OK] Maven installed
)
echo.

echo Checking Node.js...
node --version 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [X] Node.js not found in PATH
    echo     Install from: https://nodejs.org/
) else (
    echo [OK] Node.js installed
)
echo.

echo Checking npm...
npm --version 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [X] npm not found in PATH
) else (
    echo [OK] npm installed
)
echo.

echo Checking Docker...
docker --version 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [X] Docker not found in PATH
    echo     Install from: https://www.docker.com/products/docker-desktop
) else (
    echo [OK] Docker installed
)
echo.

echo ========================================
echo Verification complete
echo ========================================
pause
