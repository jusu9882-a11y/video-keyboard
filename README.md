# Video Keyboard

An Android IME that renders a looping video as the keyboard surface, with the keys drawn above it.

## Product goals
- Video is the keyboard background; it is not a banner or panel above the keyboard.
- Offline video backgrounds selected from device storage, plus an online-background pathway.
- Built-in and user-created themes, including adjustable key opacity and a readability overlay.
- Standard Android input-method integration and privacy-first operation.

## Architecture
- Kotlin + Android InputMethodService
- Media3 ExoPlayer for video playback
- A layered keyboard surface: video renderer underneath a transparent key layer
- Android document picker for user-selected local videos

## Status
Initial repository scaffold. Features are implemented incrementally and must pass Android build/device verification before being described as complete.

## Build
Open this project in Android Studio with a compatible Android SDK, or use Gradle:
```sh
./gradlew :app:assembleDebug
```

## Privacy
The keyboard does not need network access for local video playback or text entry. Online video support should be opt-in and must use explicit user-selected sources.

## Battery Voice Assistant

The optional Battery Voice Assistant runs as a user-started foreground service and uses Android text-to-speech (no AI or network service).

- Announces when the battery is at or below 20% while unplugged.
- Announces when a charger is connected.
- Announces when the battery reaches 100% while connected, then repeats the saved full-charge message every 5 seconds until unplugged.
- Lets users edit all three announcement messages in the app.
- Use **Start Battery Voice Assistant** to enable monitoring and **Stop Battery Voice Assistant** to stop it. The ongoing notification indicates that monitoring is active.

Android may restrict background services or speech availability according to device and battery settings. Device-level testing is required to confirm behavior on each manufacturer's Android build.
