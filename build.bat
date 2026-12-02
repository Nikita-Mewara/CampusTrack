@echo off
setlocal enabledelayedexpansion

echo ==============================================================================
echo  CampusTrack: Building Project
echo  VIT University Course Project - Review 2
echo ==============================================================================

set "JAVA_BIN=C:\Users\mewar\OneDrive\Videos\oracleJdk-27\bin"
if not exist "%JAVA_BIN%\javac.exe" (
    where javac >nul 2>nul
    if %errorlevel% neq 0 (
        echo [ERROR] Java compiler javac.exe not found!
        pause
        exit /b 1
    )
    set "JAVAC_CMD=javac"
) else (
    set "JAVAC_CMD=%JAVA_BIN%\javac.exe"
)

echo Using compiler: %JAVAC_CMD%

if not exist bin mkdir bin

set "CLASSPATH=lib\mysql-connector-j-8.4.0.jar;lib\jakarta.servlet-api-6.0.0.jar;lib\h2-2.3.232.jar;lib\javafx-sdk-21.0.2\lib\*"

echo Compiling Java source files...
dir /s /b src\main\java\*.java > sources.txt
"%JAVAC_CMD%" -encoding UTF-8 -cp "%CLASSPATH%" -d bin @sources.txt
set COMPILE_STATUS=%errorlevel%
del sources.txt

if %COMPILE_STATUS% equ 0 (
    echo.
    echo [SUCCESS] Compilation completed successfully into bin\ directory!
) else (
    echo.
    echo [ERROR] Compilation failed with status code %COMPILE_STATUS%
    exit /b %COMPILE_STATUS%
)
