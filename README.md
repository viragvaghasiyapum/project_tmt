require java 21 : https://www.oracle.com/de/java/technologies/downloads/#java21
maven

commands: 
maven clean compile
mvn javafx:run

## Testing

- Run unit test pipeline: `mvn clean verify`
- Run integration tests: `mvn -Pintegration-tests verify`
- Coverage report: `target/site/jacoco/index.html`
- Coverage gate (core scope) is enforced in `pom.xml` during `verify`
- Run CSV stress tests: `mvn -Pintegration-tests,stress-tests verify -Dtmt.csv.stress.rows=8000 -Dtmt.csv.import.max.seconds=240 -Dtmt.csv.export.max.seconds=180`
- Optional physical QR scanner validation (skipped by default):
	- PowerShell: `$env:TMT_RUN_QR_HARDWARE_TESTS='true'; $env:TMT_QR_PORT='COM3'; mvn "-Dtest=QRScannerServiceHardwareTest" test`
	- If scanner hardware is unavailable, this test is skipped and should not be treated as a regression.

## CI/CD Design

- Full design document: `CI_CD_TEST_SUITE.md`
- CI workflow: `.github/workflows/ci.yml`
- Nightly integration workflow: `.github/workflows/integration-nightly.yml`
- Tag-based release build: `.github/workflows/release.yml`
- GitLab pipeline: `.gitlab-ci.yml`
