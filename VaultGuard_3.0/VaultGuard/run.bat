@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo Java was not found. Install a 64-bit JDK 21 and add java to PATH.
  pause
  exit /b 1
)
where mvn >nul 2>nul
if errorlevel 1 (
  echo Apache Maven was not found. Install Maven 3.9+ and add mvn to PATH.
  pause
  exit /b 1
)
echo Building VaultGuard and running verification...
call mvn clean verify
if errorlevel 1 (
  echo Verification failed. Review the Maven output above.
  pause
  exit /b 1
)
echo Starting the JavaFX desktop application...
call mvn javafx:run
if errorlevel 1 (
  echo VaultGuard could not start. Check the JavaFX/Maven output above.
  pause
  exit /b 1
)
endlocal
