# HA Native

Native-first Android client for Home Assistant. The application uses the Home Assistant WebSocket API directly and does not embed Lovelace or a WebView.

## Modules

- `core:model`: pure Kotlin domain models.
- `core:domain`: pure Kotlin repository contracts and use cases.
- `core:network`: Ktor WebSocket/HTTP infrastructure and JSON DTO mapping.
- `core:data`: reactive repositories, DataStore and Android Keystore persistence.
- `core:designsystem`: Material 3 components and Home Assistant theme resolution.
- `feature:*`: Compose screens and ViewModels.
- `app`: Android composition root and dependency injection.

## Verification

```bash
./gradlew assembleDebug testDebugUnitTest ktlintCheck
```

The root `testDebugUnitTest` task also runs tests from pure JVM modules. Network and repository tests use local fixtures and fakes; a Home Assistant instance is not required.

## Security

Access tokens are encrypted with an Android Keystore AES/GCM key before being persisted. Cleartext HTTP is supported for trusted local Home Assistant installations; HTTPS is recommended whenever the instance is reachable outside the local network.
