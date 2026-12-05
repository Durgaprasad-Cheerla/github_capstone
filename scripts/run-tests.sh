#!/usr/bin/env bash
set -euo pipefail

PRIMARY_JIRA_KEY="SCRUM-240"

# Always run from repo root
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

mkdir -p reports

# Run unit+integration (default excludes E2E)
set +e
./mvnw clean verify
VERIFY_EXIT=$?
set -e

# Run E2E profile
set +e
./mvnw verify -Pe2e
E2E_EXIT=$?
set -e

# Copy artifacts
mkdir -p reports/surefire-reports-default reports/surefire-reports-e2e reports/jacoco
cp -R target/surefire-reports/* reports/surefire-reports-default/ 2>/dev/null || true
# The e2e run also writes to target/surefire-reports; preserve by copying after run
cp -R target/surefire-reports/* reports/surefire-reports-e2e/ 2>/dev/null || true
cp -R target/site/jacoco/* reports/jacoco/ 2>/dev/null || true

# Build summary from surefire XML and jacoco CSV
BRANCH_NAME="$(git rev-parse --abbrev-ref HEAD)"
GIT_SHA="$(git rev-parse HEAD)"
TS="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"

function summarize_dir() {
  local dir="$1"
  local total=0 failed=0 skipped=0 time=0
  shopt -s nullglob
  for f in "$dir"/TEST-*.xml; do
    local t f2 s tm
    t=$(grep -oE 'tests="[0-9]+"' "$f" | head -n1 | grep -oE '[0-9]+' || echo 0)
    f2=$(grep -oE 'failures="[0-9]+"' "$f" | head -n1 | grep -oE '[0-9]+' || echo 0)
    # count errors as failures too
    local e2
    e2=$(grep -oE 'errors="[0-9]+"' "$f" | head -n1 | grep -oE '[0-9]+' || echo 0)
    s=$(grep -oE 'skipped="[0-9]+"' "$f" | head -n1 | grep -oE '[0-9]+' || echo 0)
    tm=$(grep -oE 'time="[0-9.]+"' "$f" | head -n1 | cut -d'"' -f2 || echo 0)
    total=$((total + t))
    failed=$((failed + f2 + e2))
    skipped=$((skipped + s))
    # bash can't do float math reliably; ignore duration aggregation
  done
  local passed=$((total - failed - skipped))
  echo "$total $passed $failed $skipped"
}

DEFAULT_SUMMARY=( $(summarize_dir "reports/surefire-reports-default") )
E2E_SUMMARY=( $(summarize_dir "reports/surefire-reports-e2e") )

TOTAL=$((DEFAULT_SUMMARY[0] + E2E_SUMMARY[0]))
PASSED=$((DEFAULT_SUMMARY[1] + E2E_SUMMARY[1]))
FAILED=$((DEFAULT_SUMMARY[2] + E2E_SUMMARY[2]))
SKIPPED=$((DEFAULT_SUMMARY[3] + E2E_SUMMARY[3]))

COVERAGE="UNKNOWN"
if [ -f "target/site/jacoco/jacoco.csv" ]; then
  # CSV header: GROUP,PACKAGE,CLASS,INSTRUCTION_MISSED,INSTRUCTION_COVERED,BRANCH_MISSED,BRANCH_COVERED,LINE_MISSED,LINE_COVERED,...
  LINE_MISSED=$(awk -F',' 'NR>1 {sum+=$8} END {print sum+0}' target/site/jacoco/jacoco.csv)
  LINE_COVERED=$(awk -F',' 'NR>1 {sum+=$9} END {print sum+0}' target/site/jacoco/jacoco.csv)
  DEN=$((LINE_MISSED + LINE_COVERED))
  if [ $DEN -gt 0 ]; then
    COVERAGE=$(awk -v c="$LINE_COVERED" -v d="$DEN" 'BEGIN { printf("%.2f%%", (c/d)*100) }')
  fi
fi

cat > reports/test-summary.md <<EOF
# Test Summary ($PRIMARY_JIRA_KEY)

- Timestamp (UTC): $TS
- Branch: $BRANCH_NAME
- Commit: $GIT_SHA

## Results

| Suite | Total | Passed | Failed | Skipped |
|---|---:|---:|---:|---:|
| Unit + Integration (default) | ${DEFAULT_SUMMARY[0]} | ${DEFAULT_SUMMARY[1]} | ${DEFAULT_SUMMARY[2]} | ${DEFAULT_SUMMARY[3]} |
| E2E (Selenium, -Pe2e) | ${E2E_SUMMARY[0]} | ${E2E_SUMMARY[1]} | ${E2E_SUMMARY[2]} | ${E2E_SUMMARY[3]} |
| **Overall** | **$TOTAL** | **$PASSED** | **$FAILED** | **$SKIPPED** |

## Coverage

- JaCoCo line coverage: $COVERAGE

## Exit codes

- mvn clean verify exit code: $VERIFY_EXIT
- mvn verify -Pe2e exit code: $E2E_EXIT
EOF

# Exit with failure if any suite failed
if [ $VERIFY_EXIT -ne 0 ] || [ $E2E_EXIT -ne 0 ]; then
  exit 1
fi
