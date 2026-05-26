# Campaign Monitor Java SDK (Unofficial)

> **Unofficial** Java SDK for the [Campaign Monitor API](https://www.campaignmonitor.com/api/),
> generated from the OpenAPI 3.4 specification.
>
> The official-but-stale client lives at
> [campaignmonitor/createsend-java](https://github.com/campaignmonitor/createsend-java).
> This SDK is an independent, modern replacement built at Marigold.

[![CI](https://github.com/meetmarigold/campaignmonitor-java-sdk/actions/workflows/ci.yml/badge.svg)](https://github.com/meetmarigold/campaignmonitor-java-sdk/actions/workflows/ci.yml)

## Requirements

- Java 21+
- No other runtime dependencies beyond Jackson 2.17+ and SLF4J

## Installation

```xml
<!-- Maven -->
<dependency>
  <groupId>com.meetmarigold.createsend</groupId>
  <artifactId>campaignmonitor-java-sdk</artifactId>
  <version>0.1.0</version>
</dependency>
```

```kotlin
// Gradle (Kotlin DSL)
implementation("com.meetmarigold.createsend:campaignmonitor-java-sdk:0.1.0")
```

## Usage

### API Key authentication

```java
import main.java.com.createsend.CreateSendClient;
import com.createsend.api.CampaignsApi;

CreateSendClient client = CreateSendClient.withApiKey("your-api-key").build();
CampaignsApi campaigns = client.api(CampaignsApi.class);
```

### OAuth2 authentication

```java
import main.java.com.createsend.CreateSendClient;
import auth.main.java.com.createsend.OAuth2Credentials;

OAuth2Credentials creds = new OAuth2Credentials(accessToken, refreshToken, expiresInSeconds);

CreateSendClient client = CreateSendClient.withOAuth(creds)
    .oauthRefresher(expired -> myTokenService.refresh(expired.getRefreshToken()))
    .build();
```

### Error handling

```java
import exception.main.java.com.createsend.RateLimitedException;

try{
var result = campaigns.campaignsList(clientId, ...);
    }catch(
RateLimitedException e){
    // back off and retry
    Thread.

sleep(Duration.ofSeconds(e.getRetryAfterSeconds()));
    }
```

## Building from source

```bash
./gradlew build
```

## Live API smoke test (optional)

Use this to validate the wrapper against a real Campaign Monitor account.

1. Copy the env template and fill in your real values.
2. Run only the live smoke test class.

```zsh
cp .env.example .env
source .env
./gradlew --no-daemon cleanTest test --tests com.createsend.LiveApiSmokeTest --info
```

Required env vars in `.env`:

- `CM_RUN_LIVE_TESTS=true`
- `CM_API_KEY=...`
- `CM_CLIENT_ID=...` (recommended)

Generated code lands in `build/generated/openapi/` and is wired automatically
into the compile task — do not edit it by hand. See [ARCHITECTURE.md](ARCHITECTURE.md).

## Spec

This SDK is generated from `createsend-openapi-v3.4.yaml` (126 paths, 152 operations).
The spec was sourced from Campaign Monitor's OpenAPI document and lives in this repo
as the source of truth. To update the SDK, update the spec and re-run `./gradlew build`.

## License

MIT — same as the upstream `campaignmonitor/createsend-java`.
