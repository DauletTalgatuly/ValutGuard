@echo off
setlocal
cd /d "%~dp0"
where mvn >nul 2>nul
if errorlevel 1 (
  echo Apache Maven was not found. Install Maven 3.9+ and add it to PATH.
  pause
  exit /b 1
)
call mvn clean package
if errorlevel 1 (
  echo Build failed. Review the Maven output above.
  pause
  exit /b 1
)
java -cp target\vaultguard-1.0.0.jar kz.kaznaru.vaultguard.app.ConsoleApp
endlocal
