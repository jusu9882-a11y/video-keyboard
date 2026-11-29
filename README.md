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
- Optional direct HTTPS MP4/HLS streaming through Media3

## App navigation and interface

The control app is organized into three focused destinations: **Studio** for 3D keycap finish and depth, **Backgrounds** for selecting a local video, and **Settings** for battery voice announcements. A persistent bottom navigation bar keeps these areas separate, with a compact header, dark high-contrast surfaces, and clear primary actions. The UI is built with native Android views and scales using density-independent dimensions. Online backgrounds accept direct HTTPS MP4 and HLS (.m3u8) stream URLs. Webpage URLs (including standard YouTube watch links) are not direct media streams. Online playback requires internet access; local video remains available offline.

## 3D Floating Keys

The keyboard now draws raised 3D keycaps directly on its Canvas layer, with extruded side faces, shaded top surfaces, edge highlights, and a press-down animation. The video remains on the TextureView beneath the key layer. Four selectable materials are provided: Mechanical 3D, Glass 3D, Neon 3D, and Soft 3D. The app also exposes a key-depth control. After changing material or depth, reopen the keyboard so the IME view reloads the saved settings.

The 3D effect is rendered geometry rather than a static keyboard image. Actual appearance and touch feel should still be checked on physical devices at different screen sizes and refresh rates.

## Status
The 3D keycap renderer and its settings are implemented in source. CI build verification and physical-device verification are tracked separately; do not treat a successful build as proof of device-level visual quality.

## Build
Open this project in Android Studio with a compatible Android SDK, or use Gradle:
```sh
./gradlew :app:assembleDebug
```

## Privacy
The keyboard requests internet permission so users can opt in by entering a direct HTTPS video stream. Local video playback and text entry remain available offline. Only the user-selected stream URL is used; the app does not crawl video sites.

## Battery Voice Assistant

The optional Battery Voice Assistant runs as a user-started foreground service and uses Android text-to-speech (no AI or network service).

- Announces when the battery is at or below 20% while unplugged.
- Announces when a charger is connected.
- Announces when the battery reaches 100% while connected, then repeats the saved full-charge message every 5 seconds until unplugged.
- Lets users edit all three announcement messages in the app.
- Use **Start Battery Voice Assistant** to enable monitoring and **Stop Battery Voice Assistant** to stop it. The ongoing notification indicates that monitoring is active.

Android may restrict background services or speech availability according to device and battery settings. Device-level testing is required to confirm behavior on each manufacturer's Android build.

## Branded splash screen

On launch, Video Keyboard displays a brief dark navy and cyan opening screen with the message **POWERED BY JUSU TECH TEAM**, then fades into the existing three-tab interface. The splash remains visible briefly (five seconds including its fade). The Studio, Backgrounds, and Settings layout is unchanged.
