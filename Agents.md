# AGENTS.md

## Project Objective
Native-first Android application for Home Assistant (no Lovelace WebView).
The UI is dynamically generated from Home Assistant Areas, Domains, and user Favorites via the Home Assistant WebSocket API.

---

## Core Working Principles
- **English Only:** Use English only for all code comments, commit messages, and documentation.
- **Think Before Coding:** State assumptions explicitly before implementing. If requirements are unclear or ambiguous, stop and ask.
- **Simplicity First:** Write the minimum code that solves the problem. Avoid speculative abstractions or unnecessary complexity.
- **Surgical Changes:** Every changed line must trace directly to the user's request. Do not touch unrelated code.
- **Goal-Driven Execution:** Turn every task into a concrete, runnable check (test, build, linter) and loop until it passes.

---

## Architecture Rules

### Strict Clean Architecture & Single Responsibility (Mandatory)
The project MUST strictly follow Clean Architecture principles with a unidirectional dependency rule pointing inward:

`Domain ← Application / UseCases ← Infrastructure / Data & Presentation`

- **Single Responsibility Principle (SRP):** Every module, class, function, and handler must have one clear, well-scoped responsibility.
- **Pure Domain Layer (`:core:domain`):** Contains core business models, repository interfaces, and UseCases. Zero Android, Ktor, Compose, or serialization framework dependencies.
- **Infrastructure / Data Layer (`:core:network`, `:core:data`):** Implements repository interfaces defined in `:core:domain`, handles WebSocket/REST communication, DTO parsing, local persistence, and mapping from DTOs to Domain models.
- **Presentation Layer (`:core:designsystem`, `:feature:*`, `:app`):** Jetpack Compose UI and ViewModels (UDF / MVI with `StateFlow`). ViewModels interact exclusively with Domain UseCases/repositories—never directly with DTOs or network clients.

---

## Tech Stack
- **Language:** Kotlin (Coroutines, Flow, `kotlinx.serialization`)
- **UI:** Jetpack Compose + Material 3 (no XML layouts; XML only for manifest/icons)
- **Networking:** Ktor Client (OkHttp engine) for WebSocket + REST
- **DI:** Koin (keeps `:core:domain` and `:core:network` Android-agnostic for potential KMP/iOS portability)
- **Storage:** Jetpack DataStore (preferences/favorites) + Android Keystore (auth token)
- **Testing:** JUnit, Coroutines Test, Turbine (for `Flow` assertions)

---

## Project-Specific Rules
- **No WebView / No Lovelace:** Never embed a WebView or parse `lovelace/config`.
- **Strict DTO / Domain Separation:** JSON payloads from Home Assistant (`DTO`) must never leak outside `:core:network` / `:core:data`.
- **Offline Testability:** All network and repository logic must be testable without a live Home Assistant instance using JSON fixtures and fake WebSocket streams.
- **Optimistic UI:** Every entity control action must apply an optimistic state update and roll back cleanly if `call_service` fails.

---

## Mandatory Verification Commands
Run and verify these checks after every task before considering it complete:
- **Build:** `./gradlew assembleDebug`
- **Unit Tests:** `./gradlew testDebugUnitTest`
- **Lint / Format:** `./gradlew ktlintCheck` (once configured)