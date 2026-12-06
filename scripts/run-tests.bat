@echo off
rem Runs unit and integration tests, then the Selenium test, and writes reports\test-summary.md.
cd /d "%~dp0.."

rem Delete only the files this script creates
if exist reports\test-summary.md del /q reports\test-summary.md
if exist reports\jacoco rmdir /s /q reports\jacoco
if exist reports\surefire-reports-default rmdir /s /q reports\surefire-reports-default
if exist reports\surefire-reports-e2e rmdir /s /q reports\surefire-reports-e2e
if not exist reports mkdir reports

rem Suite 1: unit and integration tests, plus the JaCoCo report
call mvn clean verify
set DEFAULT_EXIT=%ERRORLEVEL%
if exist target\surefire-reports xcopy /e /i /y /q target\surefire-reports reports\surefire-reports-default >nul
if exist target\site\jacoco xcopy /e /i /y /q target\site\jacoco reports\jacoco >nul

rem Suite 2: Selenium tests (needs Chrome)
call mvn clean verify -Pe2e
set E2E_EXIT=%ERRORLEVEL%
if exist target\surefire-reports xcopy /e /i /y /q target\surefire-reports reports\surefire-reports-e2e >nul

rem Summary, built only from the copied report folders
powershell -NoProfile -ExecutionPolicy Bypass -File "scripts\test-summary.ps1" -DefaultExit %DEFAULT_EXIT% -E2eExit %E2E_EXIT%

if not exist reports\test-summary.md (
  echo ERROR: reports\test-summary.md was not written
  exit /b 2
)
if not "%DEFAULT_EXIT%"=="0" exit /b %DEFAULT_EXIT%
if not "%E2E_EXIT%"=="0" exit /b %E2E_EXIT%
exit /b 0
