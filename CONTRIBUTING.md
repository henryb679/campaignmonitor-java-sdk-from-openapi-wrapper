# Contributing

## Ground rules

- **Edit the spec, not the generated code.** All files under `build/generated/` are
  regenerated on every build. Changes there are silently overwritten. If the API surface
  is wrong, fix `createsend-openapi-v3.4.yaml` instead.

- **Hand-written code lives in `src/`.** Auth facade, exception types, and ergonomic
  helpers belong here. Keep them thin — the generated client does the heavy lifting.

- **Tests are required.** New hand-written behaviour needs JUnit 5 tests. Generated code
  is covered by WireMock fixture tests in `src/test/`.

## Local build

```bash
./gradlew build          # generate + compile + test
./gradlew test           # test only
./gradlew javadoc        # generate Javadoc
./gradlew spotlessApply  # auto-format
```

## Regenerating the client

```bash
./gradlew openApiGenerate
```

Treat the resulting diff in `build/generated/` as a review surface. Pin the generator
version in `gradle/libs.versions.toml` so bumps are explicit and reviewable.

## Updating the spec

The spec at `createsend-openapi-v3.4.yaml` is the source of truth. To update:

1. Replace/patch the YAML
2. Run `./gradlew openApiGenerate`
3. Fix any compile errors
4. Update tests for new/changed operations
5. Update README examples if the API surface changed

## Code style

Formatting is enforced by Spotless (Google Java Format). Run `./gradlew spotlessApply`
before committing, or configure a pre-commit hook:

```bash
echo './gradlew spotlessApply' > .git/hooks/pre-commit
chmod +x .git/hooks/pre-commit
```

## Release process

Tag `vX.Y.Z` on `main`. The `release.yml` workflow publishes to Maven Central automatically.
Secrets required (configured in repo settings):

- `SONATYPE_USERNAME` / `SONATYPE_TOKEN` — Sonatype Central Portal credentials
- `GPG_SIGNING_KEY` / `GPG_SIGNING_PASSPHRASE` — GPG key for artifact signing
