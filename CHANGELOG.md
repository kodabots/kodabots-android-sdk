# Changelog

## Unreleased

### Bug fixes

- Android: fixed a crash (`ActivityNotFoundException`) when the chat page or one of its frames navigated to a `blob:` URL. `blob:`, `data:` and `about:` URLs now load in the WebView instead of being sent to an external app.
- Android: `javascript:`, `file:` and `content:` navigations are blocked instead of being passed to an external app, including links from `onLinkClicked`.
- Android: a frame can no longer open an external app (e.g. the dialer) without a user tap; such navigations are blocked.
- Android: the chat base URL is now matched on a URL boundary, so look-alike addresses such as `https://web.eu-pl.koda.ai.example.com` or `https://web.eu-pl.koda.ai@example.com` are opened outside the SDK instead of inside the chat WebView.
- Android: opening an external link, a `tel:` link or a link from `onLinkClicked` no longer crashes the app when no installed app can handle it; the SDK logs a warning instead.
- Android: only the `tel:` scheme opens the dialer (previously any URL starting with `tel`, e.g. `telegram://`, did).

## 2.4.0

### Bug fixes

- iOS: the timeout error screen is now hidden when the chatbot finishes loading after the timeout has already fired. Previously it could stay over the conversation and was still read by VoiceOver.
- The HTTP client now uses explicit platform engines (OkHttp on Android, Darwin on iOS) instead of ServiceLoader discovery, which avoids disk reads during SDK initialization.

### Dependencies

- Updated lottie-ios to 4.6.1. If your shared module or `Podfile` declares `lottie-ios`, update it to the same version.
- Updated Ktor to 3.5.2, kotlinx-coroutines to 1.11.0 and kotlinx-serialization to 1.11.0.

### Build compatibility

- Pinned BuildKonfig to 0.21.2 and constrained the Kotlin Gradle plugin to prevent a transitive upgrade to Kotlin 2.4.
- Standardized Kotlin plugins, the standard library, and test libraries on Kotlin 2.3.21, with language/API level 2.3 and JVM target 17.
- Replaced the serialization Gradle plugin dependency in `commonMain` with the multiplatform JSON runtime.
- Aligned coroutine dependencies on 1.11.0 and removed the legacy `native-mt` dependency.
- Migrated the Android sample from `kotlinOptions` to `compilerOptions`.
- Aligned Lottie's deployment target in the synthetic CocoaPods project with the SDK's iOS 16 minimum for current Xcode builds.

## 2.3.0

### New features

**Custom base URLs in `KodaBotsConfig`**

You can now override the chatbot web URL and REST API URL per driver instance. Useful for staging environments and white-label deployments.

Android:
```kotlin
val config = KodaBotsConfig().apply {
    customBaseUrl = "https://staging.example.com/mobile/v1/"
    customBaseRestUrl = "https://staging-api.example.com/sdk/v1"
}
```

iOS:
```swift
let config = KodaBotsConfig(
    customBaseUrl: "https://staging.example.com/mobile/v1/",
    customBaseRestUrl: "https://staging-api.example.com/sdk/v1"
)
```

Both fields are optional — when `nil`/`null`, the SDK uses its built-in default URLs.

---

### Breaking changes

**`customClientId` removed from `KodaBotsConfig`**

Use `customClientToken` instead (available since 2.2.0).

Before:
```kotlin
config.customClientId = "your_token"
```
After:
```kotlin
config.customClientToken = "your_token"
```

---

### Bug fixes

- Fixed an issue where the WebView would open the configured base URL in an external browser instead of navigating within the WebView.
