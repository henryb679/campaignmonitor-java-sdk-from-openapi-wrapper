# Architecture

## Generation pipeline

```
createsend-openapi-v3.4.yaml
        │
        ▼
openapi-generator-gradle-plugin (7.x)
        │  generator: java / library: native
        ▼
build/generated/openapi/src/main/java/
  com/createsend/api/         ← generated API classes (one per tag)
  com/createsend/api/model/   ← generated DTOs
  com/createsend/api/invoker/ ← generated ApiClient, ApiException, auth
        │
        ▼  (wired into sourceSets["main"] by build.gradle.kts)
src/main/java/com/meetmarigold/createsend/
  CreateSendClient.java         ← entry point / builder
  auth/OAuth2Credentials.java   ← token state
  auth/OAuth2TokenRefresher.java← refresh callback interface
  exception/*.java              ← typed API exceptions
```

## Key design decisions

| Decision | Choice | Reason |
|---|---|---|
| Generator | `openapi-generator` `java` + `native` | Zero extra HTTP deps; uses JDK 11 `HttpClient` |
| JSON | Jackson 2.17+ | Current stable; broad ecosystem |
| Auth | Request interceptor injected into `ApiClient` | Keeps auth outside generated code |
| Rate limits | Response interceptor → `RateLimitedException` | Preserves `Retry-After` value |
| OAuth refresh | `OAuth2TokenRefresher` callback | User-supplied; avoids hardcoding token-endpoint behavior |

## Rule: do not edit generated code

Everything under `build/generated/openapi/` is regenerated on every build.
To change the generated surface:

1. Edit `createsend-openapi-v3.4.yaml`
2. Run `./gradlew openApiGenerate`
3. Review the diff — treat it like a migration

To fix a generator bug, pin or upgrade `openapi-generator` in `gradle/libs.versions.toml`
and check whether the output diff is acceptable.

## Module coordinates

- **GroupId:** `com.meetmarigold.createsend` (namespace we control on Maven Central)
- **ArtifactId:** `campaignmonitor-java-sdk`
- **Generated package root:** `com.createsend.api.*` (API surface namespace)

The split exists because `com.createsend` on Maven Central is owned by Campaign Monitor;
we publish under our own groupId while keeping the generated API package familiar.
