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

## Features

- Home Assistant WebSocket authentication, commands, live state events and automatic reconnection.
- Area/device/entity registry resolution, favorites, global search and optimistic entity controls.
- Material You and dynamic Home Assistant themes with safe fallbacks.
- Long-Lived Access Token and OAuth2 Authorization Code with PKCE.
- Local/external URL selection based on the current Wi-Fi SSID.
- A Glance app widget showing favorite entities.

## OAuth2

The default redirect URI is `ha-native://oauth`. Register the client and redirect URI with the Home Assistant OAuth provider before starting the flow. If another redirect URI is used, update the activity intent filter in `app/src/main/AndroidManifest.xml` to match its scheme and host. The callback `state` is verified before tokens are accepted.

## Wi-Fi URL selection

The local URL is used only when the current SSID exactly matches the configured local SSID. Other or unknown SSIDs use the external URL. If no external URL is available, the app disconnects instead of falling back to the local URL. Android version-dependent permission is required to read the SSID; the settings screen requests it explicitly.

## App widget

`res/xml/favorite_widget_info.xml` and `res/layout/favorite_widget_loading.xml` are technical AppWidget host resources required by Glance. Screen UI remains Compose-only; no XML screen layouts are used.
