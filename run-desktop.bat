@echo off
setlocal

set "JAVA_BIN=C:\Users\mewar\OneDrive\Videos\oracleJdk-27\bin"
if not exist "%JAVA_BIN%\java.exe" (
    where java >nul 2>nul
    if %errorlevel% neq 0 (
        echo [ERROR] java.exe not found!
        exit /b 1
    )
    set "JAVA_CMD=java"
) else (
    set "JAVA_CMD=%JAVA_BIN%\java.exe"
)

set "CLASSPATH=bin;lib\mysql-connector-j-8.4.0.jar;lib\jakarta.servlet-api-6.0.0.jar;lib\h2-2.3.232.jar"
set "JAVAFX_MODULES=lib\javafx-sdk-21.0.2\lib"

echo ==============================================================================
echo  Launching CampusTrack JavaFX Desktop Application...
echo ==============================================================================

"%JAVA_CMD%" --module-path "%JAVAFX_MODULES%" --add-modules javafx.controls,javafx.fxml,javafx.graphics -cp "%CLASSPATH%" com.campustrack.ui.CampusTrackApp
