@echo off
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle is not installed. Use GitHub Actions or install Gradle 8.9+.
  exit /b 127
)
gradle %*
