@echo off
setlocal enabledelayedexpansion

set PRIMARY_JIRA_KEY=SCRUM-240

REM Always run from repo root
cd /d %~dp0\..

if not exist reports mkdir reports

REM Run unit + integration (default excludes E2E)
call .\mvnw.cmd clean verify
set VERIFY_EXIT=%ERRORLEVEL%

REM Run E2E (Selenium)
call .\mvnw.cmd verify -Pe2e
set E2E_EXIT=%ERRORLEVEL%

REM Copy artifacts
if not exist reports\surefire-reports-default mkdir reports\surefire-reports-default
if not exist reports\surefire-reports-e2e mkdir reports\surefire-reports-e2e
if not exist reports\jacoco mkdir reports\jacoco

if exist target\surefire-reports xcopy /E /I /Y target\surefire-reports\* reports\surefire-reports-default\ >nul
REM After E2E run, target\surefire-reports has the latest; copy again
if exist target\surefire-reports xcopy /E /I /Y target\surefire-reports\* reports\surefire-reports-e2e\ >nul
if exist target\site\jacoco xcopy /E /I /Y target\site\jacoco\* reports\jacoco\ >nul

for /f %%B in ('git rev-parse --abbrev-ref HEAD') do set BRANCH_NAME=%%B
for /f %%C in ('git rev-parse HEAD') do set GIT_SHA=%%C

REM Summarize surefire XML via PowerShell (installed on Windows)
set DEFAULT_TOTAL=0
set DEFAULT_FAILED=0
set DEFAULT_SKIPPED=0
set E2E_TOTAL=0
set E2E_FAILED=0
set E2E_SKIPPED=0

for /f "usebackq tokens=1,2,3" %%a in (`powershell -NoProfile -Command "$files=Get-ChildItem -Path 'reports/surefire-reports-default' -Filter 'TEST-*.xml' -ErrorAction SilentlyContinue; $t=0;$f=0;$s=0; foreach($x in $files){[xml]$d=Get-Content $x.FullName; $t+=[int]$d.testsuite.tests; $f+=[int]$d.testsuite.failures + [int]$d.testsuite.errors; $s+=[int]$d.testsuite.skipped}; Write-Output ($t.ToString()+' '+$f.ToString()+' '+$s.ToString())"`) do (
  set DEFAULT_TOTAL=%%a
  set DEFAULT_FAILED=%%b
  set DEFAULT_SKIPPED=%%c
)

for /f "usebackq tokens=1,2,3" %%a in (`powershell -NoProfile -Command "$files=Get-ChildItem -Path 'reports/surefire-reports-e2e' -Filter 'TEST-*.xml' -ErrorAction SilentlyContinue; $t=0;$f=0;$s=0; foreach($x in $files){[xml]$d=Get-Content $x.FullName; $t+=[int]$d.testsuite.tests; $f+=[int]$d.testsuite.failures + [int]$d.testsuite.errors; $s+=[int]$d.testsuite.skipped}; Write-Output ($t.ToString()+' '+$f.ToString()+' '+$s.ToString())"`) do (
  set E2E_TOTAL=%%a
  set E2E_FAILED=%%b
  set E2E_SKIPPED=%%c
)

set /a DEFAULT_PASSED=DEFAULT_TOTAL-DEFAULT_FAILED-DEFAULT_SKIPPED
set /a E2E_PASSED=E2E_TOTAL-E2E_FAILED-E2E_SKIPPED
set /a TOTAL=DEFAULT_TOTAL+E2E_TOTAL
set /a FAILED=DEFAULT_FAILED+E2E_FAILED
set /a SKIPPED=DEFAULT_SKIPPED+E2E_SKIPPED
set /a PASSED=TOTAL-FAILED-SKIPPED

set COVERAGE=UNKNOWN
if exist target\site\jacoco\jacoco.csv (
  for /f "usebackq tokens=*" %%L in (`powershell -NoProfile -Command "$csv=Import-Csv 'target/site/jacoco/jacoco.csv'; $miss=($csv|Measure-Object -Property LINE_MISSED -Sum).Sum; $cov=($csv|Measure-Object -Property LINE_COVERED -Sum).Sum; if(($miss+$cov) -gt 0){ '{0:N2}%%' -f (100*$cov/($miss+$cov)) } else { 'UNKNOWN' }"`) do set COVERAGE=%%L
)

for /f %%T in ('powershell -NoProfile -Command "(Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')"') do set TS=%%T

(
  echo # Test Summary (%PRIMARY_JIRA_KEY%)
  echo.
  echo - Timestamp ^(UTC^): %TS%
  echo - Branch: %BRANCH_NAME%
  echo - Commit: %GIT_SHA%
  echo.
  echo ## Results
  echo.
  echo ^| Suite ^| Total ^| Passed ^| Failed ^| Skipped ^|
  echo ^|---^|---:^|---:^|---:^|---:^|
  echo ^| Unit + Integration ^(default^) ^| %DEFAULT_TOTAL% ^| %DEFAULT_PASSED% ^| %DEFAULT_FAILED% ^| %DEFAULT_SKIPPED% ^|
  echo ^| E2E ^(Selenium, -Pe2e^) ^| %E2E_TOTAL% ^| %E2E_PASSED% ^| %E2E_FAILED% ^| %E2E_SKIPPED% ^|
  echo ^| **Overall** ^| **%TOTAL%** ^| **%PASSED%** ^| **%FAILED%** ^| **%SKIPPED%** ^|
  echo.
  echo ## Coverage
  echo.
  echo - JaCoCo line coverage: %COVERAGE%
  echo.
  echo ## Exit codes
  echo.
  echo - mvn clean verify exit code: %VERIFY_EXIT%
  echo - mvn verify -Pe2e exit code: %E2E_EXIT%
) > reports\test-summary.md

if not "%VERIFY_EXIT%"=="0" exit /b 1
if not "%E2E_EXIT%"=="0" exit /b 1
exit /b 0
