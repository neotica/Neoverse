# AGENTS.md

## Repo map
Kotlin/Compose Multiplatform monorepo with several apps. `:app` is now a chat-and-friends Neoverse app; the world/Alexandria features are hidden and no longer wired into it.

- `:app` — Neoverse Android phone app (`id.neotica.neoverse`). Current scope: auth, conversations, friends, chat, profile. Koin entry: `app/src/main/kotlin/id/neotica/neoverse/di/CoreModules.kt`.
- `legacy/` — standalone Neoverse Legacy chat + friends app (`id.neotica.neoverse.legacy`) for old devices. Java 7 / API 3, its own Gradle project under `legacy/`; not part of the root build.
- `:neoversewear` — legacy Wear OS app (same applicationId). Out of scope for the chat refactor.
- `:hadall` — legacy Alexandria app for Android + iOS. Android id `id.neotica.hadall`, Kotlin package `id.neotica.alexandria`, iOS framework `Hadall`. Out of scope.
- `alexandria/` — Xcode project for the Hadall app. Not a Gradle module.
- `iosApp/` — separate SwiftUI Neoverse iOS app; only embeds `core:core` + `core:domain`. Not part of the chat refactor.
- `feature/alexandria` — shared KMP library still used by Hadall. No longer used by `:app`.
- `feature/world`, `feature/tavern`, `feature/raven`, `core:ui`, `core:network`, `core:firebase` — legacy modules kept in the repo but not in `:app` dependencies.

## Current backend
- Auth and chat base URLs are configured in `core/core/src/commonMain/kotlin/id/neotica/neoverse/utils/Constants.kt` (`authBaseUrl`, `chatBaseUrl`, `chatWebSocketUrl`).
- Auth: Neoserver auth.
- Chat: Rust/Axum/SQLx Nusk service.
- Backend contracts: `docs/nusk/BACKEND.md`, `docs/nusk/openapi.yaml`, and `docs/nusk/DATABASE.md`.
- Auth uses access + refresh JWTs. Refresh through `GET /auth/reload` with the refresh token as bearer.

## Commands
- Build/test the phone app:
  - `./gradlew :app:assembleDebug`
  - `./gradlew :app:testDebugUnitTest`
  - `./gradlew :app:installDebug` (device/emulator)
- Focused module checks: `./gradlew :core:chat:compileDebugKotlin`, `:feature:auth:compileDebugKotlinAndroid`, `:feature:home:compileDebugKotlin`, `:feature:chat:compileDebugKotlin`, `:feature:friend:compileDebugKotlin`.
- Build/test the legacy chat app (standalone; JDK 8 required):
  - `cd legacy && JAVA_HOME=/path/to/jdk8 ./gradlew test assembleDebug`
  - `cd legacy && JAVA_HOME=/path/to/jdk8 ./gradlew assembleRelease`
  - CI: `.github/workflows/legacy.yml`.
- `:neoversewear`, `:hadall`, and the iOS Xcode projects are out of scope. Do not treat their failures as regressions unless the task touches them.
- No ktlint/detekt/format task is configured; Kotlin style is `official`.

## Setup gotchas
- `:app` no longer uses Firebase or Google Services. Do not add `google-services.json` or Firebase initialization back.
- `hadall/google-services.json` remains legacy and is gitignored.
- `local.properties` is local-only (SDK path/signing credentials). Never commit or print it.
- Toolchain: Gradle 8.13, AGP 8.11.1, Kotlin 2.2.0, JDK 17; `:app` requests a Java 11 toolchain. compileSdk 37; minSdk 26.
- Dependency versions live in `gradle/libs.versions.toml`; use `libs.*` and type-safe `projects.*` accessors.
- CI (`.github/workflows/release.yml`) builds the modern app on `develop`/`main` and `v*` tags; on tags it attaches `Neoverse-<tag>.apk` to the GitHub Release. `.github/workflows/legacy.yml` builds/tests the legacy app on `develop`/`main` and tags, debug-signs PRs, and attaches `NeoverseLegacy-v<legacyVersionName>.apk` to the same tagged release. Tags that are not exact `vX.Y.Z` (e.g., `v2.0.1-rc1` or four-component tags) are prereleases. The modern job runs no tests.
- `legacy/` is a separate Gradle 3.5 / AGP 2.3.2 project (`minSdkVersion 3`, Java 7, `HttpURLConnection`, raw `org.json`, custom WebSocket client). Do not add it to the root `Neoverse/settings.gradle.kts`; build it with `legacy/gradlew` and JDK 8.
- Legacy backend URLs are hardcoded in `legacy/app/build.gradle` and mirror the modern app with HTTP/WS: `http://dev.neotica.id`, `http://dev.neotica.id/nusk`, `ws://dev.neotica.id/nusk/v1/ws`.
- Legacy CI signs with `KEYSTORE_BASE_64`, `RELEASE_KEYSTORE_ALIAS`, `RELEASE_KEYSTORE_PASSWORD`, and `RELEASE_KEY_PASSWORD` when present; pull requests are debug-signed, and tagged builds require a valid keystore and attach the legacy APK to the combined GitHub Release. Tagged builds also POST the signed legacy APK to `https://public.neotica.id/publish` (HoloMarket, no auth; `200`/`202` are success). Legacy builds do not use Firebase.

## Architecture notes
- Routes live in `core/routes/src/commonMain/kotlin/id/neotica/routes/Screen.kt`. The phone chat uses `Screen.Conversation`; the old `Screen.Chat` remains for legacy Wear code.
- Koin is manual. `:app` includes `authModules`, `profileModules`, `chatModules`, `ktorModule`, and its own view-model module.
- Auth (`feature/auth`):
  - Ktor client for the configured auth base URL.
  - `TokenStore` expect/actual (Android EncryptedSharedPreferences, iOS NSUserDefaults for now).
  - `SessionRepositoryImpl` implements both `SessionRepository` and `TokenProvider`.
  - Login/register/verification/password reset follow the Neoserver auth contract.
- Chat:
  - `core:chat` is an Android-only Ktor REST + WebSocket module (`id.neotica.chat.client`), including the Nusk friend REST API.
  - `ChatRealtimeClient` owns the WebSocket reconnect loop.
  - `ConversationRepositoryImpl` implements the domain `ConversationRepository`.
  - Friends are REST-only (no WebSocket events): request/list/accept/decline/cancel/unfriend. Add-chat still uses exact username lookup through `POST /v1/conversations`.
  - No push notifications, avatars, groups, or message attachments.
- `core:domain` owns `Conversation`, `ChatMessage`, `Friend`, `FriendRequest`, `ConversationRepository`, `FriendRepository`, `SessionRepository`, and `TokenProvider`.
- `:app` depends on `feature:friend` (Nusk-based), but still must not depend on `core:database`, `core:network`, `core:firebase`, `core:camera`, or `feature:world`.
- `core:database` now owns `ProfileEntity`/`ProfileDao` in `id.neotica.database.profile`; it no longer depends on `feature:profile`.
- `core:ktor` installs `WebSockets` in its shared `HttpClient`; `core:chat` is the consumer.
- Profile is minimal: username + default avatar + account actions. Profile editing/avatar/camera are not wired.
- UI uses `core:ui-shared` (`id.neotica.ui.shared`). Legacy `core:ui` is only for the abandoned world/Wear modules.
- Legacy chat (`legacy/`) mirrors the modern chat + friends scope in a separate Java app: login/register/reset, conversation list, add chat by exact username, thread with REST history/send/delete, WebSocket primary with REST polling fallback, friend requests/list/accept/decline/cancel/unfriend, add friend, minimal settings/logout. It does not reuse modern Kotlin modules.
- The old Firebase friend APIs in `core:domain`/`core:database`/`core:network` remain for out-of-scope `hadall`/`neoversewear`; do not wire them into `:app` or `legacy/`.
- Active phone screens follow `XState` / `XViewModel` / `XView` / `XRoute`:
  - `XView` is stateless: no Koin, no `NavController`, no business `remember`.
  - `XRoute` owns Koin, event collection, navigation, and toast/dialog wiring.
  - Compose-only mechanics (`LazyListState`, sheet state, animations) stay in the View.
  - Shared controlled fields live in `core/ui-shared/components/textfield` and `ControlledNeoSearchBar`.
  - Each active screen has a `@Preview` using fake state and no-op callbacks.
- `feature/alexandria` files live under `src/commonMain/kotlin/id.neotica/alexandria/...` (literally `id.neotica`).
- KMP modules use two Android setups:
  - legacy `com.android.library` + `androidTarget`: `androidMain`, `androidUnitTest`/`androidInstrumentedTest`.
  - new `com.android.kotlin.multiplatform.library`: `androidLibrary {}`, `androidHostTest`/`androidDeviceTest`.
- iOS framework base names are fixed (`coreNeoverse`, `domain`, `roomKit`, `ktorKit`, `firebaseKit`, `routesKit`, `ComposeUIKit`, `authKit`, `profileKit`, `Hadall`, `shared`).
- JVM targets are mixed: `core:domain` and `feature:profile` use JVM 17, most others use 11.

## Testing quirks
- `core:domain` uses JUnit 5 (`android-junit5` + Jupiter); most other modules use JUnit 4 + Mockito + `kotlinx-coroutines-test`.
- `:app:testDebugUnitTest` is the quick verification for app-shell changes.
- The chat backend is external; client code can be tested with Ktor `MockEngine` and a fake `SessionRepository`. End-to-end chat requires the configured Nusk service.
- Legacy app tests use JUnit 4 + Mockito 1.10.19 and `testOptions.unitTests.returnDefaultValues = true`; run them with the legacy Gradle wrapper and JDK 8.
