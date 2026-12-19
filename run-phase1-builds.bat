@echo off
echo ========================================
echo Nexa Services - Phase 1 Build Script
echo ========================================
echo.

REM Frontend setup
echo [1/5] Installing frontend dependencies...
cd frontend
call npm install
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: npm install failed
    exit /b 1
)
echo.

echo [2/5] Running frontend build...
call npm run build
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Frontend build failed
    exit /b 1
)
echo.

echo [3/5] Running frontend lint...
call npm run lint
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Frontend lint failed
    exit /b 1
)
echo.

REM Backend setup
cd ..\backend
echo [4/5] Running backend build...
call mvn clean compile
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Backend compile failed
    exit /b 1
)
echo.

echo [5/5] Running backend tests...
call mvn test
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Backend tests failed
    exit /b 1
)
echo.

cd ..
echo ========================================
echo Phase 1 builds completed successfully!
echo ========================================
