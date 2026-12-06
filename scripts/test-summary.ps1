param(
    [string]$DefaultExit = "unknown",
    [string]$E2eExit = "unknown"
)

$inv = [System.Globalization.CultureInfo]::InvariantCulture

function Get-Counts([string]$folder, [string]$mode) {
    $tests = 0; $failures = 0; $errors = 0; $skipped = 0; $seconds = 0.0
    if (Test-Path $folder) {
        foreach ($file in Get-ChildItem -Path $folder -Filter "TEST-*.xml") {
            if ($mode -eq "e2e") {
                if ($file.Name -notlike "TEST-*E2E.xml") { continue }
            } else {
                if ($file.Name -like "TEST-*E2E.xml") { continue }
            }

            [xml]$doc = Get-Content -Raw -Path $file.FullName
            $suite = $doc.testsuite
            $tests    += [int]$suite.tests
            $failures += [int]$suite.failures
            $errors   += [int]$suite.errors
            $skipped  += [int]$suite.skipped
            if ($suite.time) { $seconds += [double]::Parse(($suite.time -replace ',', ''), $inv) }
        }
    }
    $failed = $failures + $errors
    [pscustomobject]@{
        Total   = $tests
        Passed  = $tests - $failed - $skipped
        Failed  = $failed
        Skipped = $skipped
        Seconds = [math]::Round($seconds, 1)
    }
}

$unit = Get-Counts "reports\surefire-reports-default" "default"
$e2e  = Get-Counts "reports\surefire-reports-e2e" "e2e"
$total   = $unit.Total   + $e2e.Total
$passed  = $unit.Passed  + $e2e.Passed
$failed  = $unit.Failed  + $e2e.Failed
$skipped = $unit.Skipped + $e2e.Skipped

$coverage = "not available"
$csv = "reports\jacoco\jacoco.csv"
if (Test-Path $csv) {
    $rows = Import-Csv $csv
    $missed  = ($rows | ForEach-Object { [int]$_.LINE_MISSED }  | Measure-Object -Sum).Sum
    $covered = ($rows | ForEach-Object { [int]$_.LINE_COVERED } | Measure-Object -Sum).Sum
    if (($missed + $covered) -gt 0) {
        $coverage = ([math]::Round(100.0 * $covered / ($missed + $covered), 2)).ToString($inv) + "%"
    }
}

$branch = (git rev-parse --abbrev-ref HEAD)
$commit = (git rev-parse HEAD)
$timestamp = (Get-Date).ToUniversalTime().ToString("yyyy-MM-dd HH:mm:ss") + " UTC"

$summary = @"
# Test Summary

- Timestamp: $timestamp
- Branch: $branch
- Commit: $commit

## Results

| Suite | Total | Passed | Failed | Skipped | Seconds |
|---|---:|---:|---:|---:|---:|
| Unit and integration (mvn clean verify) | $($unit.Total) | $($unit.Passed) | $($unit.Failed) | $($unit.Skipped) | $($unit.Seconds) |
| Selenium E2E classes (mvn clean verify -Pe2e) | $($e2e.Total) | $($e2e.Passed) | $($e2e.Failed) | $($e2e.Skipped) | $($e2e.Seconds) |
| **Overall** | **$total** | **$passed** | **$failed** | **$skipped** | |

## Coverage

- JaCoCo line coverage: $coverage (unit and integration run only, the Selenium run is not included)

## Exit codes

- mvn clean verify: $DefaultExit
- mvn clean verify -Pe2e: $E2eExit
"@

Set-Content -Path "reports\test-summary.md" -Value $summary -Encoding UTF8