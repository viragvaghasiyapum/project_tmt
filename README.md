# Thesis Management Tool (TMT)

Desktop application for the examination office at Universität Marburg to register, track, and manage student thesis records. Staff can scan paper forms via QR code, edit records, and import or export data as CSV.

## Requirements

- Java 21 (JDK)
- Maven 3.9+

## Run locally

```bash
mvn javafx:run
```

Data is stored under `%USERPROFILE%\.tmt\data` on Windows (or `~/.tmt/data` on Linux/macOS).

## Tests and CI

```bash
mvn test          # 222 unit/integration tests (in-memory H2)
mvn verify        # tests + JaCoCo coverage report (report only, not a gate)
```

Every main-source class has a matching `*Test` under `src/test/java`. The build's
acceptance criterion is **all tests passing**; JaCoCo produces a coverage report
(`target/site/jacoco/index.html`) for visibility but does **not** fail the build on
a coverage percentage.

GitLab CI runs automatically on push and merge requests (see `.gitlab-ci.yml`).

## Build & deploy

Build the fat JAR (the `jpackage` input):

```bash
mvn package -Pfat-jar -DskipTests
```

Native installers (`.exe`/`.deb`/`.dmg`) are built with `jpackage`, or
automatically via GitHub Actions on version tags (`v*`) if the project is mirrored
to GitHub (`.github/workflows/build-installers.yml`).
