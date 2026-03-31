# CI/CD and Test Suite Design

## your work is going to be audited by claude and codex by chatgpt.

## Goals
- Provide fast and reliable feedback on every pull request.
- Separate fast unit tests from slower integration tests.
- Produce build artifacts on version tags.
- Make test growth predictable for all modules (config, services, entities, UI controllers).

## Pipeline Design

### GitLab CI/CD (deployable baseline)
Pipeline file: `.gitlab-ci.yml`

Stages:
1. `test` → `mvn clean verify`
2. `integration` → `mvn -Pintegration-tests verify`
3. `stress` (scheduled/manual) → CSV large-file stress profile
4. `package` (tags) → `mvn clean package -DskipTests`

Notes:
- Uses JDK 21 + Maven 3.9 image.
- Caches `.m2/repository` for faster pipelines.
- Exposes surefire/failsafe/jacoco artifacts for debugging.

### 1) CI (per PR and branch push)
Workflow: `.github/workflows/ci.yml`

Runs on:
- `pull_request`
- pushes to `main`, `master`, `develop`

Stages:
1. Checkout
2. JDK 21 setup with Maven cache
3. `mvn clean verify`
4. Upload test and coverage artifacts (`surefire`, `jacoco`)

Matrix:
- OS: Ubuntu + Windows
- Java: 21

Why:
- Catches OS-specific issues (paths, file handling) early.
- Keeps feedback loop under normal PR timing.

### 2) Integration Regression (nightly + manual)
Workflow: `.github/workflows/integration-nightly.yml`

Runs on:
- nightly schedule (`02:00 UTC`)
- manual trigger (`workflow_dispatch`)

Stages:
1. Checkout
2. JDK 21 setup
3. `mvn -Pintegration-tests verify`
4. Upload `failsafe` reports

Why:
- Runs slower suite without blocking every PR.
- Keeps database/service flows healthy over time.

### 3) CD Artifact Packaging (tag release)
Workflow: `.github/workflows/release.yml`

Runs on:
- push tags matching `v*` (for example `v1.0.0`)

Stages:
1. Checkout
2. JDK 21 setup
3. `mvn clean package -DskipTests`
4. Upload JAR artifacts

Why:
- Provides reproducible build output from tagged versions.
- Forms a base for future publishing (GitHub Releases, package registries, installers).

## Maven Test Architecture

Configured in `pom.xml`:
- JUnit 5 (`junit-jupiter`)
- Surefire for unit tests (`*Test.java`)
- Failsafe for integration tests (`*IT.java`)
- JaCoCo coverage generation at `verify`
- JaCoCo `check` quality gate on core backend scope

Current coverage gate:
- `LINE` covered ratio minimum: `50%`
- Scope excludes: `app.ui/**`, `app.serial/**`, `app.Main`

Why this scope:
- Keeps quality gate focused on deterministic backend logic.
- Avoids blocking CI on JavaFX/hardware-heavy paths where automated tests are expensive and brittle.

Default behavior:
- Unit tests run in `verify`
- Integration tests are skipped by default (`skipITs=true`)

Integration profile:
- `-Pintegration-tests` sets `skipITs=false`

Stress profile:
- `-Pstress-tests` runs dedicated `*StressIT` suites.
- Default integration runs exclude stress tests to keep PR feedback fast.

## Test Suite Structure

Path layout:
- `src/test/java/app/utils` for utility tests
- `src/test/java/app/services` for service/pagination/filter tests
- `src/test/resources` for future test data and test-specific config

Naming:
- Unit tests: `ClassNameTest`
- Integration tests: `FeatureNameIT`

Initial baseline tests added:
- `ValidationUtilsTest`
- `SearchResultTest`
- `FilterCriteriaTest`
- `ThesisSearchFilterTest`

## Recommended Coverage Strategy

### Phase 1 (now)
- Core pure-logic classes: validators, mappers, value objects, pagination/filter behavior.
- Target: stable, deterministic tests with no external dependencies.

### Phase 2
- Service-level integration tests (DB reads/writes, query correctness).
- Add test fixtures and isolated test database state.

### Phase 3
- Controller-level tests for important user flows.
- Keep JavaFX UI tests selective (critical interactions only) to avoid flakiness.

## Local Commands

Unit-only quality gate:
- `mvn clean verify`

Run integration tests:
- `mvn -Pintegration-tests verify`

Run CSV stress and robustness tests:
- `mvn -Pintegration-tests,stress-tests verify -Dtmt.csv.stress.rows=8000 -Dtmt.csv.import.max.seconds=240 -Dtmt.csv.export.max.seconds=180`

Coverage output:
- `target/site/jacoco/index.html`

## Quality Gates (Suggested)
- PR must pass CI workflow.
- No failing unit tests.
- Nightly integration run should stay green.
- Core coverage gate must pass in Maven `verify`.
- Coverage should trend upward release-over-release (raise gate gradually: 50% → 60% → 70%+).
