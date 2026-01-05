# Repository Guidelines

## Project Structure & Module Organization
`src/main/java/org/cgdi/cgdimeeting` houses the Spring Boot application, split into `controller`, `service`, `repository`, `dto`, `entity`, and `listener` packages—mirror this layout for new modules so dependencies stay clear. Cross-cutting settings belong in `config/`, and shared enums or exceptions already have dedicated folders. Runtime assets and configuration live in `src/main/resources` (`application.yml`, templates, static content), while reusable SQL snippets are under `/sql`. Stress and soak assets (Artillery, JMeter, WebSocket harnesses) live in `/stress-test`, and integration fixtures or logs should never pollute `src/`.

## Build, Test, and Development Commands
- `./mvnw clean verify` — resolves dependencies, runs unit tests, and produces a clean target folder.
- `./mvnw spring-boot:run` — launches the API locally using the active profile from `application.yml`.
- `./mvnw test -Dspring.profiles.active=test` — executes JUnit 5 suites against the in-memory stack.
- `npm --prefix stress-test run test:quick` — fires a 60s load probe to spot regressions before merging.

## Coding Style & Naming Conventions
Stick to Java 17, 4-space indentation, and Lombok annotations where already used to avoid boilerplate. Classes follow functional suffixes (`MeetingService`, `MeetingRepository`, `MeetingResponseDto`); keep DTOs immutable and validate inputs with `jakarta.validation` annotations. Expose REST handlers via `@RestController` classes under `controller`, and stash shared configuration (e.g., AMQP, Mongo, OSS) in dedicated `@Configuration` classes. Run your IDE’s formatter with import ordering (statics first, alphabetized) so diffs stay minimal.

## Testing Guidelines
All new logic requires unit coverage in `src/test/java/org/cgdi/cgdimeeting`, mirroring the package of the code under test. Use Spring Boot’s test slices plus Mockito for service and listener isolation, and assert DTO serialization via `@JsonTest` when applicable. Keep descriptive method names such as `shouldCreateMeetingWhen...`, and aim for at least 80% line coverage on services and repositories (verify via IDE or JaCoCo if configured). Run the Node stress harness only after functional tests are green, and capture large result artifacts outside version control (e.g., ignored subfolders under `logs/`).

## Commit & Pull Request Guidelines
History currently favors short, imperative summaries (`first commit`). Continue that style with scoped prefixes where helpful (`feat: add meeting listener`). Commits must stay focused; include schema or configuration bumps alongside the code that depends on them. Pull requests need: concise description of the change, linked issue or ticket, screenshots or API samples for user-facing behavior, and explicit rollout or migration notes. Request at least one review from an owner of the touched module and wait for CI success before merging.

## Security & Configuration Tips
Store secrets exclusively in environment variables or externalized config; never commit credentials to `application.yml` or the `/stress-test` scripts. Document new configuration keys inside `DEPLOYMENT.md` and provide sane defaults behind profile switches. When handling files (OSS or MinIO clients), validate extensions and size limits in the service layer, and keep transient files inside `logs/` or an OS temp directory that is wiped on shutdown.
