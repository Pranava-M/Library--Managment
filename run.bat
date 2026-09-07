@echo off
setlocal
REM Builds the project if needed and starts it. No Maven, no database, no downloads.
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
  echo.
  echo   A JDK ^(Java 17 or newer^) is required, but "javac" was not found.
  echo   Install Temurin JDK 21 from https://adoptium.net then reopen this window.
  echo.
  pause
  exit /b 1
)

if not exist out (
  echo Compiling, this takes about 20 seconds...
  mkdir out
  dir /s /b src\*.java > sources.txt
  javac -d out @sources.txt
  if errorlevel 1 (
    echo.
    echo   Compilation failed. See the messages above.
    pause
    exit /b 1
  )
  del sources.txt
  echo Compiled.
)

echo Starting Athenaeum. Keep this window open while you use the app.
java -cp out com.library.LibraryApplication %*
if errorlevel 1 pause
