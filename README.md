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
