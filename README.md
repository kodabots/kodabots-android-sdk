# KodaBots SDK

A Kotlin Multiplatform SDK for integrating KodaBots AI-powered chatbot into your applications.

**Supported platforms:**
- Android (native Android apps)
- Kotlin Multiplatform (Android + iOS)

**Requirements:**
- Android: `minSdk` 26, JVM target 17
- iOS: iOS 16.0, CocoaPods
- Kotlin Multiplatform projects: Kotlin 2.3 or newer

> [!IMPORTANT]
> **iOS requires manual asset setup.** Unlike Android, where the SDK bundles default assets automatically, iOS developers must add two assets to their app manually:
>
> 1. **Loading animation** — Add `default_loader.json` to your Xcode project (ensure it is a member of your app target). The SDK looks for this file in the main app bundle by default.
> 2. **Error screen image** — Add a "something went wrong" image to your app's asset catalog (e.g. `Assets.xcassets`) and pass it to `KodaBotsTimedOutConfig.image`:
>    ```swift
>    timeoutConfig.image = UIImage(named: "went_wrong")
>    ```
>    Without this, the timeout/error screen will show no image.
>
> Both assets are included automatically on Android.

## Installation

### 1. Add Maven Repository

Add the KodaBots Maven repository to your `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()

        // Add KodaBots Maven repository
        maven {
            url = uri("https://europe-maven.pkg.dev/kodaai-mobile-sdk/kotlin-sdk")
        }
    }
}
```

### 2. Add Dependency

Choose the appropriate dependency based on your project type:

#### For Android-only Apps

Add the dependency to your app-level `build.gradle.kts`:

```kotlin
dependencies {
    implementation("ai.koda.mobile.sdk:koda-core2-android:2.4.1")
}
```

> **Note:** For Android-only projects, you can use `implementation()`. The Android-specific artifact includes all necessary components for the SDK to work.

#### For Kotlin Multiplatform Apps

Add the SDK dependency to your shared module's `build.gradle.kts`:

```kotlin
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                // IMPORTANT: Use api(), not implementation()
                api("ai.koda.mobile.sdk:koda-core2:2.4.1")
            }
        }
    }

    // iOS Framework Configuration
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true

            // Export KodaBots SDK for iOS
            export("ai.koda.mobile.sdk:koda-core2:2.4.1")
        }
    }

    cocoapods {
        // ... your existing cocoapods config ...
        framework {
            // ... existing framework config ...
            export("ai.koda.mobile.sdk:koda-core2:2.4.1")  // Export SDK types to iOS
        }
        // Required: declare lottie-ios so Kotlin/Native can interop with it
        pod("lottie-ios") {
            moduleName = "Lottie"
            version = "4.6.1"
        }
    }
}
```

**Why `api()` is required for KMP:** The SDK provides platform-specific UI components (Fragment for Android, UIViewController for iOS) that your native apps need to access directly. Using `api()` makes these types transitively available to your Android and iOS apps.

**iOS Framework Configuration:**
- `baseName = "Shared"` - This is the name of your iOS framework. You'll use `import Shared` in your Swift code to access the SDK. You can change "Shared" to any name that fits your project (e.g., "MyAppShared", "Core", etc.).
- `export()` - This declaration ensures that KodaBots SDK types are accessible from your iOS app when using the shared framework.
- `pod("lottie-ios")` - Required because KodaBots SDK uses Lottie internally. Your shared module must declare this pod so the Kotlin/Native compiler can resolve the Lottie interop types.

**Xcode 27:** `lottie-ios` 4.6.1 declares a deployment target of iOS 13.0, but Xcode 27 accepts 15.0 and newer. Gradle builds the pod in its own generated Pods project, so tasks such as `podBuildLottie-iosIosSimulator` fail with `'IPHONEOS_DEPLOYMENT_TARGET' is set to 13.0`. Add this at the top level of your shared module's `build.gradle.kts`:

```kotlin
tasks.matching { it.name == "podInstallSyntheticIos" }.configureEach {
    val podsProject = layout.buildDirectory.file("cocoapods/synthetic/ios/Pods/Pods.xcodeproj/project.pbxproj")
    doLast {
        val file = podsProject.get().asFile
        file.writeText(
            file.readText().replace("IPHONEOS_DEPLOYMENT_TARGET = 13.0;", "IPHONEOS_DEPLOYMENT_TARGET = 16.0;")
        )
    }
}
```

This does not cover your app's own Pods project, which also needs the `Podfile` hook from [step 4](#4-configure-ios-cocoapods).

### 3. Configure Android

Add your client token to `AndroidManifest.xml`:

```xml
<application>
    <!-- Your other configuration -->

    <meta-data
        android:name="ai.koda.mobile.sdk.ClientToken"
        android:value="YOUR_CLIENT_TOKEN_HERE"/>
</application>
```

### 4. Configure iOS CocoaPods

The SDK uses [lottie-ios](https://github.com/airbnb/lottie-ios) internally for the loading animation. You need to add it to your `Podfile` alongside your shared KMP module:

```ruby
target 'YourApp' do
    use_frameworks!
    platform :ios, '16.0'

    pod 'Shared', :path => '../shared'  # your KMP shared module
    pod 'lottie-ios', '4.6.1'
end

# Xcode 27: lottie-ios declares iOS 13.0, below the supported minimum of 15.0
post_install do |installer|
    installer.pods_project.targets.each do |target|
        target.build_configurations.each do |config|
            if config.build_settings['IPHONEOS_DEPLOYMENT_TARGET'].to_f < 16.0
                config.build_settings['IPHONEOS_DEPLOYMENT_TARGET'] = '16.0'
            end
        end
    end
end
```

Without the `post_install` hook, Xcode 27 fails to build the `lottie-ios` targets. If your `Podfile` already has a `post_install` block, add the loop to it, because CocoaPods allows only one.

Then run:

```bash
pod install
```

Open the generated `.xcworkspace` file instead of `.xcodeproj` from now on.

### 5. Configure iOS

Add the required keys to your `Info.plist`:

```xml
<!-- Client Token -->
<key>KodaBotsClientToken</key>
<string>YOUR_CLIENT_TOKEN_HERE</string>

<!-- Privacy Permissions -->
<key>NSMicrophoneUsageDescription</key>
<string>We need access to your microphone to record voice messages.</string>

<key>NSCameraUsageDescription</key>
<string>We need access to your camera to take photos.</string>

<key>NSPhotoLibraryUsageDescription</key>
<string>We need access to your photo library to select photos.</string>
```

## Quick Start

### Android

#### 1. Initialize SDK in Application Class

```kotlin
class MyApplication : Application() {

    private val callbacks: (KodaBotsCallbacks) -> Unit = { callback ->
        when (callback) {
            is KodaBotsCallbacks.Event -> {
                Log.d("KodaBots", "Event: ${callback.type}, Params: ${callback.params}")
            }
            is KodaBotsCallbacks.Error -> {
                Log.e("KodaBots", "Error: ${callback.error}")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        val config = KodaBotsConfig().apply {
            progressConfig = KodaBotsProgressConfig().apply {
                progressColor = Color.RED
                backgroundColor = Color.WHITE
            }
            noCameraPermissionInfo = "Camera permission is required to take photos."
        }

        val success = KodaBotsSDK.init(
            AndroidKodaBotsSDKDriver(
                context = this,
                callbacks = callbacks,
                config = config
            )
        )

        if (!success) {
            Log.e("KodaBots", "SDK initialization failed")
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        KodaBotsSDK.uninitialize()
    }
}
```

#### 2. Prepare Fragment Container

Create a container in your layout XML (`res/layout/activity_main.xml`):

```xml
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/fragment_container"
    android:layout_width="match_parent"
    android:layout_height="match_parent" />
```

#### 3. Display Chatbot Fragment

```kotlin
class MainActivity : AppCompatActivity() {

    private var kodaBotsFragment: KodaBotsWebViewFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Generate the chatbot fragment
        kodaBotsFragment = KodaBotsSDK.generateScreen() as? KodaBotsWebViewFragment

        // Display in the container
        supportFragmentManager.beginTransaction().apply {
            replace(R.id.fragment_container, kodaBotsFragment!!)
            commit()
        }
    }
}
```

### iOS

> **Note:** In the examples below, we use `import Shared` instead of `import KodaBotsKit`. This is because you're integrating the SDK through your Kotlin Multiplatform shared module. The framework name "Shared" comes from the `baseName` you configured in your `build.gradle.kts` (see Installation step 2). This shared framework exports the KodaBots SDK types, making them accessible in your iOS app.

#### 1. Initialize SDK

```swift
import UIKit
import Shared

@main
class AppDelegate: UIResponder, UIApplicationDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?
    ) -> Bool {

        let config = KodaBotsConfig(
            userProfile: UserProfile(),
            blockId: nil,
            progressConfig: KodaBotsProgressConfig(
                backgroundColor: UIColor.white,
                progressColor: UIColor.red
            ),
            timeoutConfig: nil,
            customClientToken: nil
        )

        let driver = IosKodaBotsSDKDriver(
            config: config,
            callbacks: { callback in
                if let event = callback as? KodaBotsEvent {
                    print("Event: \(event.type), Params: \(event.params)")
                } else if let error = callback as? KodaBotsError {
                    print("Error: \(error.error)")
                }
            }
        )

        let success = KodaBotsSDK.shared.doInit(driver: driver)
        if !success {
            print("SDK initialization failed")
        }

        return true
    }
}
```

#### 2. Display Chatbot View Controller

```swift
import UIKit
import Shared

class ViewController: UIViewController {

    override func viewDidLoad() {
        super.viewDidLoad()

        // Generate the chatbot view controller
        if let chatVC = KodaBotsSDK.shared.generateScreen() as? UIViewController {
            addChild(chatVC)
            view.addSubview(chatVC.view)

            // Setup constraints
            chatVC.view.translatesAutoresizingMaskIntoConstraints = false
            NSLayoutConstraint.activate([
                chatVC.view.topAnchor.constraint(equalTo: view.topAnchor),
                chatVC.view.bottomAnchor.constraint(equalTo: view.bottomAnchor),
                chatVC.view.leadingAnchor.constraint(equalTo: view.leadingAnchor),
                chatVC.view.trailingAnchor.constraint(equalTo: view.trailingAnchor)
            ])

            chatVC.didMove(toParent: self)
        }
    }
}
```

## Configuration

### KodaBotsConfig

#### Android

```kotlin
class KodaBotsConfig {
    var userProfile = UserProfile()              // User profile data
    var blockId: String? = null                  // Initial conversation block ID
    var progressConfig: KodaBotsProgressConfig?  // Loading screen customization
    var timeoutConfig: KodaBotsTimedOutConfig?   // Timeout screen customization
    var noCameraPermissionInfo: String?          // Message when camera permission denied
    var customClientToken: String?               // Override client token from manifest
    var customBaseUrl: String? = null            // Override chatbot web URL
    var customBaseRestUrl: String? = null        // Override REST API base URL
}
```

#### iOS

```kotlin
class KodaBotsConfig(
    var userProfile: UserProfile = UserProfile(),
    var blockId: String? = null,
    var progressConfig: KodaBotsProgressConfig? = null,
    var timeoutConfig: KodaBotsTimedOutConfig? = null,
    var customClientToken: String? = null,       // Override client token from Info.plist
    var customBaseUrl: String? = null,           // Override chatbot web URL
    var customBaseRestUrl: String? = null        // Override REST API base URL
)
```

### KodaBotsProgressConfig

Configure the loading screen appearance.

#### Android

```kotlin
KodaBotsProgressConfig().apply {
    backgroundColor = Color.WHITE           // Background color
    progressColor = Color.RED               // Progress indicator color
    customAnimationPath = "custom_anim.json" // Path to custom Lottie animation
}
```

#### iOS

```swift
KodaBotsProgressConfig(
    backgroundColor: UIColor.white,         // Background color
    progressColor: UIColor.red,             // Tint color applied to the Lottie animation
    customAnimation: nil                    // Custom Lottie animation (nil = default)
)
```

To use a custom animation, provide a `CustomAnimation` with the name of your Lottie JSON file:

```swift
KodaBotsProgressConfig(
    backgroundColor: UIColor.white,
    progressColor: nil,
    customAnimation: CustomAnimation(
        name: "my_loader",      // Lottie JSON filename (without .json)
        subdirectory: nil,      // Subdirectory in bundle (optional)
        bundle: Bundle.main     // Bundle containing the file
    )
)
```

### KodaBotsTimedOutConfig

Configure the timeout error screen.

#### Android

```kotlin
KodaBotsTimedOutConfig().apply {
    timeout = 20000L                        // Timeout in milliseconds
    image = ContextCompat.getDrawable(context, R.drawable.error_image)
    backgroundColor = Color.WHITE
    buttonText = "Retry"
    buttonColor = Color.BLUE
    buttonTextColor = Color.WHITE
    buttonFont = Typeface.DEFAULT_BOLD
    buttonFontSize = 16f
    message = "Connection timed out. Please try again."
    messageTextColor = Color.BLACK
    messageFont = Typeface.DEFAULT
    messageFontSize = 14f
}
```

#### iOS

```swift
let timeoutConfig = KodaBotsTimedOutConfig()
timeoutConfig.timeout = 20                  // Timeout in seconds
timeoutConfig.image = UIImage(named: "went_wrong")
timeoutConfig.backgroundColor = UIColor.white
timeoutConfig.buttonText = "Retry"
timeoutConfig.buttonColor = UIColor.blue
timeoutConfig.message = "Connection timed out. Please try again."
timeoutConfig.messageTextColor = UIColor.black
timeoutConfig.messageFont = UIFont.systemFont(ofSize: 14)
```

### UserProfile

User profile data to sync with the chatbot.

```kotlin
val userProfile = UserProfile().apply {
    first_name = "John"
    last_name = "Doe"
    email = "john.doe@example.com"

    // Add custom parameters
    custom_parameters["user_id"] = "12345"
    custom_parameters["subscription_tier"] = "premium"
}
```

Device information (OS, model, manufacturer, locale) is automatically collected by the SDK.

## API Reference

### KodaBotsSDK (Singleton)

Main entry point for the SDK.

```kotlin
object KodaBotsSDK {
    // Initialize the SDK
    // Note: In Swift, this method is called `doInit` instead of `init`
    fun init(driver: KodaBotsSDKDriver): Boolean

    // Check if SDK is initialized
    val isInitialized: Boolean

    // Get/Set client token
    var clientToken: String?

    // Gather device information
    fun gatherPhoneData(userProfile: UserProfile? = null): UserProfile?

    // Get unread message count (callback-based)
    fun getUnreadCount(callback: (CallResponse<Int?>) -> Unit)

    // Get unread message count (suspend-based)
    suspend fun getUnreadCount(): CallResponse<Int?>

    // Generate platform-specific UI component
    fun generateScreen(): Any?  // Returns Fragment (Android) or UIViewController (iOS)

    // Cleanup resources
    fun uninitialize()
}
```

### KodaBotsWebViewFragment (Android)

Methods available on the chatbot fragment.

```kotlin
class KodaBotsWebViewFragment : Fragment {
    // Send a conversation block with parameters
    fun sendBlock(blockId: String, params: Map<String, String>? = null): Boolean

    // Sync user profile with chatbot
    fun syncProfile(userProfile: UserProfile): Boolean

    // Simulate an error (for testing)
    fun simulateError(): Boolean
}
```

### IosKodaBotsWebViewScreen (iOS)

Methods available on the chatbot view controller.

```kotlin
class IosKodaBotsWebViewScreen {
    // Send a conversation block with parameters
    fun sendBlock(blockId: String, params: Map<String, String>? = null): Boolean

    // Sync user profile with chatbot
    fun syncUserProfile(profile: UserProfile): Boolean

    // Simulate an error (for testing)
    fun simulateError(): Boolean

    // Initialize the view controller
    fun initialize()
}
```

### CallResponse<T>

Result type for API calls.

```kotlin
sealed class CallResponse<T> {
    class Success<T>(val value: T) : CallResponse<T>()
    class Error<T>(val exception: Exception) : CallResponse<T>()
    class Timeout<T> : CallResponse<T>()
}
```

## Usage Examples

### Get Unread Message Count

#### Android (Coroutine)

```kotlin
lifecycleScope.launch {
    when (val result = KodaBotsSDK.getUnreadCount()) {
        is CallResponse.Success -> {
            val count = result.value
            Log.d("KodaBots", "Unread count: $count")
        }
        is CallResponse.Error -> {
            Log.e("KodaBots", "Error: ${result.exception.message}")
        }
        is CallResponse.Timeout -> {
            Log.e("KodaBots", "Request timed out")
        }
    }
}
```

#### Android (Callback)

```kotlin
KodaBotsSDK.getUnreadCount { result ->
    when (result) {
        is CallResponse.Success -> {
            val count = result.value
            Log.d("KodaBots", "Unread count: $count")
        }
        is CallResponse.Error -> {
            Log.e("KodaBots", "Error: ${result.exception.message}")
        }
        is CallResponse.Timeout -> {
            Log.e("KodaBots", "Request timed out")
        }
    }
}
```

#### iOS

```swift
KodaBotsSDK.shared.getUnreadCount { result in
    if let success = result as? CallResponseSuccess<NSNumber> {
        let count = success.value
        print("Unread count: \(count)")
    } else if let error = result as? CallResponseError<NSNumber> {
        print("Error: \(error.exception.localizedDescription)")
    } else if result is CallResponseTimeout<NSNumber> {
        print("Request timed out")
    }
}
```

### Sync User Profile

#### Android

```kotlin
val userProfile = UserProfile().apply {
    first_name = "Jane"
    last_name = "Smith"
    email = "jane.smith@example.com"
    custom_parameters["department"] = "Engineering"
}

val success = kodaBotsFragment?.syncProfile(userProfile)
if (success == true) {
    Log.d("KodaBots", "Profile synced successfully")
}
```

#### iOS

```swift
let userProfile = UserProfile()
userProfile.first_name = "Jane"
userProfile.last_name = "Smith"
userProfile.email = "jane.smith@example.com"
userProfile.custom_parameters["department"] = "Engineering"

if let chatScreen = kodaBotsScreen as? IosKodaBotsWebViewScreen {
    let success = chatScreen.syncUserProfile(profile: userProfile)
    if success {
        print("Profile synced successfully")
    }
}
```

### Send Conversation Block

#### Android

```kotlin
val params = mapOf(
    "product_id" to "12345",
    "action" to "view_details"
)

val success = kodaBotsFragment?.sendBlock("product_block", params)
if (success == true) {
    Log.d("KodaBots", "Block sent successfully")
}
```

#### iOS

```swift
let params = [
    "product_id": "12345",
    "action": "view_details"
]

if let chatScreen = kodaBotsScreen as? IosKodaBotsWebViewScreen {
    let success = chatScreen.sendBlock(blockId: "product_block", params: params)
    if success {
        print("Block sent successfully")
    }
}
```

## Callbacks

### Android

Handle events and errors from the chatbot:

```kotlin
private val callbacks: (KodaBotsCallbacks) -> Unit = { callback ->
    when (callback) {
        is KodaBotsCallbacks.Event -> {
            // Handle chatbot events
            val eventType = callback.type
            val eventParams = callback.params  // JSON string

            Log.d("KodaBots", "Event: $eventType")
            Log.d("KodaBots", "Params: $eventParams")
        }
        is KodaBotsCallbacks.Error -> {
            // Handle errors
            Log.e("KodaBots", "Error: ${callback.error}")
        }
    }
}
```

### iOS

```swift
let callbacks: (KodaBotsCallback) -> Void = { callback in
    if let event = callback as? KodaBotsEvent {
        // Handle chatbot events
        let eventType = event.type
        let eventParams = event.params

        print("Event: \(eventType)")
        print("Params: \(eventParams)")
    } else if let error = callback as? KodaBotsError {
        // Handle errors
        print("Error: \(error.error)")
    }
}
```

## Advanced Features

### Custom Client Token

Override the client token from manifest/Info.plist:

```kotlin
KodaBotsConfig().apply {
    customClientToken = "custom_token_here"
}
```

### Custom Base URLs

Override the default chatbot web URL and REST API URL. This is useful for staging environments or white-label deployments:

#### Android

```kotlin
val config = KodaBotsConfig().apply {
    customBaseUrl = "https://staging.example.com/mobile/v1/"  // Chatbot web URL (include trailing slash)
    customBaseRestUrl = "https://staging-api.example.com/sdk/v1"  // REST API base URL
}
```

#### iOS

```swift
let config = KodaBotsConfig(
    customBaseUrl: "https://staging.example.com/mobile/v1/",  // Chatbot web URL (include trailing slash)
    customBaseRestUrl: "https://staging-api.example.com/sdk/v1"  // REST API base URL
)
```

Both fields are optional. When `nil`, the SDK uses its built-in default URLs.

### Multiple Chatbot Instances

You can display multiple chatbot instances simultaneously, each connected to a different bot, by setting `customClientToken` in `KodaBotsConfig`. This overrides the global client token (from `AndroidManifest.xml` / `Info.plist`) for that specific instance.

#### Android

```kotlin
val config1 = KodaBotsConfig().apply {
    customClientToken = "token_for_bot_1"
}

val config2 = KodaBotsConfig().apply {
    customClientToken = "token_for_bot_2"
}

val driver1 = AndroidKodaBotsSDKDriver(context = this, callbacks = callbacks, config = config1)
val driver2 = AndroidKodaBotsSDKDriver(context = this, callbacks = callbacks, config = config2)
```

#### iOS

```swift
let config1 = KodaBotsConfig(customClientToken: "token_for_bot_1")
let config2 = KodaBotsConfig(customClientToken: "token_for_bot_2")

let driver1 = IosKodaBotsSDKDriver(config: config1, callbacks: callbacks)
let driver2 = IosKodaBotsSDKDriver(config: config2, callbacks: callbacks)
```

Each driver generates an independent screen via `generateScreen()`.

### Custom Loading Animation (Android)

Use a custom Lottie animation for the loading screen:

```kotlin
KodaBotsProgressConfig().apply {
    customAnimationPath = "custom_loading_animation.json"
}
```

Place the Lottie JSON file in your `assets` folder.

## Credits

Default loading animation: [Loader by Sinan Özkök](https://lottiefiles.com/36219-loader)
