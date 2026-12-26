# Voxneat

**Remove the noise from your audio.** Voxneat cleans a WAV file you have
already recorded — street traffic, wind, room hum — right on your phone,
with no account and no internet connection. WAV in, WAV out.

*Leer en español: [README.es.md](README.es.md)*

## What it does

1. Pick a WAV file you already recorded (or share one to Voxneat from
   WhatsApp, your recorder, or Files — Voxneat appears in Android's
   share menú).
2. Tap **CLEAN AUDIO**. The DeepFilterNet neural network removes the
   background noise on-device.
3. Listen to **Original** vs **Clean**, adjust the strength if needed,
   and share the clean WAV (48 kHz, ready for radio or messaging apps).

Your original file is never modified. The clean copy is saved to
`Downloads/Voxneat`.

## Features

- One screen, large type, no scrolling — designed to be readable at a
  glance, even outdoors.
- Bilingual interface: Spanish / English (ES | EN switch).
- Fully offline: no account, no ads, no trackers, no analytics.
- Before/after waveforms and playback to compare.
- Strength slider (soft to maximum).
- Recent files for quick re-opening.
- Receives audio from Android's share menú; shares the clean WAV back
  with the correct `audio/x-wav` type.

## Requirements

- Android 8.0 (API 26) or newer, arm64 or arm32.
- Input must be a WAV file (PCM, mono or stereo, any sample rate; it is
  converted to mono 48 kHz internally). Output is WAV 48 kHz.

## Building

You need JDK 17 and the Android SDK (platform 34, build-tools 34).

```sh
git clone https://github.com/ciscoiaia79-ops/voxneat.git
cd voxneat
./gradlew assembleRelease
```

The unsigned release APK is generated at
`app/build/outputs/apk/release/app-release-unsigned.apk`.
For a debug build: `./gradlew assembleDebug`.

## How it works / credits

Noise suppression is powered by [DeepFilterNet](https://github.com/Rikorose/DeepFilterNet)
by Hendrik Schroeter and contributors (dual-licensed MIT OR Apache-2.0),
through the [Kaleyra AndroidDeepFilterNet](https://github.com/KaleyraVideo/AndroidDeepFilterNet)
library (Apache-2.0), consumed from Maven Central as
`io.github.kaleyravideo:android-deepfilternet:0.0.8`.

Provenance of bundled binaries: the Kaleyra AAR downloaded from Maven
Central at build time contains the DeepFilterNet model (~8 MB, in
`res/raw`) and the native library `libdf.so` for arm64-v8a and
armeabi-v7a, built from the DeepFilterNet Rust code. No AAR, model, or
native binaries are stored in this repository; they come from the
published Maven Central artifact.

## License

Apache License 2.0 — see [LICENSE](LICENSE) and [NOTICE](NOTICE).
Copyright 2026 Francisco José Gil Clark.
