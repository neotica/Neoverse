# AGENTS.md

## Repo map
Kotlin/Compose Multiplatform monorepo. `:app` is a chat-and-friends Neoverse app; the old world/Alexandria/Wear modules have been removed.

- `:app` — Neoverse Android phone app (`id.neotica.neoverse`). Current scope: auth, conversations, friends, chat, profile. Koin entry: `app/src/main/kotlin/id/neotica/neoverse/di/CoreModules.kt`.
- `legacy/` — standalone Neoverse Legacy chat + friends app (`id.neotica.neoverse.legacy`) for old devices. Java 7 / API 3, its own Gradle project under `legacy/`; not part of the root build.
- `iosApp/` — separate SwiftUI Neoverse iOS app; only embeds `core:core` + `core:domain`.
- Active shared modules: `feature/auth`, `feature/profile`, `feature/home`, `feature/chat`, `feature/friend`, `core/core`, `core/domain`, `core/ui-shared`, `core/routes`, `core/ktor`, `core/chat`.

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
  - `./gradlew :app:bundleRelease`
  - `./gradlew :app:installDebug` (device/emulator)
- Focused module checks: `./gradlew :core:chat:compileDebugKotlin`, `:feature:auth:compileAndroidMain`, `:feature:home:compileDebugKotlin`, `:feature:chat:compileDebugKotlin`, `:feature:friend:compileDebugKotlin`.
- Build/test the legacy chat app (standalone; JDK 8 required):
  - `cd legacy && JAVA_HOME=/path/to/jdk8 ./gradlew test assembleDebug`
  - `cd legacy && JAVA_HOME=/path/to/jdk8 ./gradlew assembleRelease`
  - CI: `.github/workflows/legacy.yml`.
- `legacy/` and the iOS Xcode projects are separate from the root release build. Do not treat their failures as regressions unless the task touches them.
- No ktlint/detekt/format task is configured; Kotlin style is `official`.

## Setup gotchas
- `:app` does not use Firebase or Google Services. Do not add `google-services.json` or Firebase initialization back.
- `local.properties` is local-only (SDK path/signing credentials). Never commit or print it.
- Toolchain: Gradle 9.7.0, AGP 9.4.1, Kotlin 2.5.0, Compose Multiplatform 1.13.0, JDK 17; `:app` requests a Java 11 toolchain. compileSdk 37.1, targetSdk 37, minSdk 26.
- AGP 9 transitional flags are set in `gradle.properties`: `android.builtInKotlin=false` and `android.newDsl=false`. Remove them only as part of a full built-in-Kotlin/new-DSL migration.
- Dependency versions live in `gradle/libs.versions.toml`; use `libs.*` and type-safe `projects.*` accessors.
- Top-level AAB mappings are written to `app/build/outputs/mapping/release/mapping.txt`. Release builds enable R8 full mode and optimized resource shrinking.
- CI (`.github/workflows/release.yml`) builds/tests the modern app on `develop`/`main` and `v*` tags; on tags it signs and attaches `Neoverse-<tag>.apk` and `Neoverse-<tag>.aab`, and uploads the ProGuard mapping and native symbols as workflow artifacts. `.github/workflows/legacy.yml` builds/tests the legacy app on `develop`/`main` and tags, debug-signs PRs, and attaches `NeoverseLegacy-v<legacyVersionName>.apk` to combined `v*` releases or to legacy-only `legacy-v<legacyVersionName>` releases. Tags that are not exact `vX.Y.Z` (e.g., `v2.0.1-rc1` or four-component tags) are prereleases.
- `legacy/` is a separate Gradle 3.5 / AGP 2.3.2 project (`minSdkVersion 3`, Java 7, `HttpURLConnection`, raw `org.json`, custom WebSocket client). Do not add it to the root `Neoverse/settings.gradle.kts`; build it with `legacy/gradlew` and JDK 8.
- Legacy backend URLs are hardcoded in `legacy/app/build.gradle` and mirror the modern app with HTTP/WS: `http://dev.neotica.id`, `http://dev.neotica.id/nusk`, `ws://dev.neotica.id/nusk/v1/ws`.
- Legacy CI signs with `KEYSTORE_BASE_64`, `RELEASE_KEYSTORE_ALIAS`, `RELEASE_KEYSTORE_PASSWORD`, and `RELEASE_KEY_PASSWORD` when present; pull requests are debug-signed, and tagged builds require a valid keystore and attach the legacy APK to the combined GitHub Release. Tagged builds also POST the signed legacy APK to `https://public.neotica.id/publish` (HoloMarket, no auth; `200`/`202` are success). Legacy builds do not use Firebase.
- Legacy Cupcake (API 3) resources must have an unqualified `res/drawable/<name>.png` default. Density-qualified PNGs are packaged as `-v4`, and mipmap/vector-only resources are versioned `-v4`/`-v21`, so Android 1.5 cannot load them. The launcher is `@drawable/ic_launcher`, never `@mipmap/ic_launcher`; add default + density PNGs whenever adding an icon used on old screens.
- Legacy startup imports the NeoticaOS SSO session from `content://id.neotica.setup.account/session` when the provider is available. `AuthManager` records an opt-out on explicit logout/401 so bootstrap never overrides it; stock Android and unavailable/denied providers fall back to the existing manual login flow.
- Legacy Settings has a "Check for updates" button that opens HoloMarket via `id.neotica.holomarket.action.OPEN_MY_APPS` with the app package (implicit intent, no `setPackage` on API 3); it shows a Toast fallback when HoloMarket is absent. Contract: `docs/holomarket/INTENTS.md`.

## Architecture notes
- Routes live in `core/routes/src/commonMain/kotlin/id/neotica/routes/Screen.kt`. The phone chat uses `Screen.Conversation`.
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
- `core:domain` owns `Conversation`, `ChatMessage`, `Friend`, `FriendRequest`, `ConversationRepository`, `FriendRepository`, `SessionRepository`, and `TokenProvider`. The old Firebase/world models and repositories were removed.
- `:app` depends on `feature:friend` (Nusk-based).
- `core:ktor` installs `WebSockets` in its shared `HttpClient`; `core:chat` is the consumer.
- Profile is minimal: username + default avatar + account actions. Profile editing/avatar/camera are not wired.
- UI uses `core:ui-shared` (`id.neotica.ui.shared`). Moko resource images live in `core:routes` so the resources plugin is isolated from Compose Multiplatform; consumers import `id.neotica.res.*`.
- Legacy chat (`legacy/`) mirrors the modern chat + friends scope in a separate Java app: login/register/reset, conversation list, add chat by exact username, thread with REST history/send/delete, WebSocket primary with REST polling fallback, friend requests/list/accept/decline/cancel/unfriend, add friend, minimal settings/logout. It does not reuse modern Kotlin modules.
- Active phone screens follow `XState` / `XViewModel` / `XView` / `XRoute`:
  - `XView` is stateless: no Koin, no `NavController`, no business `remember`.
  - `XRoute` owns Koin, event collection, navigation, and toast/dialog wiring.
  - Compose-only mechanics (`LazyListState`, sheet state, animations) stay in the View.
  - Shared controlled fields live in `core/ui-shared/components/textfield` and `ControlledNeoSearchBar`.
  - Each active screen has a `@Preview` using fake state and no-op callbacks.
- KMP Android modules use `com.android.kotlin.multiplatform.library` with `androidLibrary {}`; the Moko-resources modules (`core:routes`) still use the deprecated alias because Moko 0.27.1 does not fully support the new `android {}` alias. Android-only modules use `com.android.library` + `org.jetbrains.kotlin.android` and compile to JVM 11.
- iOS framework base names are fixed (`coreNeoverse`, `domain`, `ktorKit`, `routesKit`, `ComposeUIKit`, `authKit`, `profileKit`). iOS targets are `iosArm64` + `iosSimulatorArm64`; `iosX64` was dropped because Compose Multiplatform 1.13 no longer publishes it.
- JVM targets are mixed: `core:domain` and `feature:profile` use JVM 17, most others use 11.

## Testing quirks
- `core:domain` no longer has JUnit 5 test wiring; Android-only modules use JUnit 4 + Mockito + `kotlinx-coroutines-test`.
- `:app:testDebugUnitTest` is the quick verification for app-shell changes.
- The chat backend is external; client code can be tested with Ktor `MockEngine` and a fake `SessionRepository`. End-to-end chat requires the configured Nusk service.
- Legacy app tests use JUnit 4 + Mockito 1.10.19 and `testOptions.unitTests.returnDefaultValues = true`; run them with the legacy Gradle wrapper and JDK 8.
