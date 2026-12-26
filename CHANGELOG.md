# Changelog

All notable changes to Voxneat are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

Resumen en español: historial de cambios de Voxneat, la app que quita el
ruido de fondo de un WAV ya grabado, sin conexión y en el teléfono.

## [0.7] - 2026-12-26

### Changed

- Now loads the official DeepFilterNet3 model with a lookahead of 2 frames
  (20 ms: `df_lookahead = 2`, `conv_lookahead = 2`) instead of the causal
  lookahead-0 model bundled by Kaleyra for live calls. Since Voxneat
  processes already-recorded files, the extra delay does not matter and the
  official configuration cleans better.
- Processing pads the audio and trims the lookahead delay, so the end of the
  recording is no longer cut off.

## [0.6] - 2026-12-26

### Fixed

- Sharing the cleaned file now declares the correct `audio/x-wav` type and a
  clean `.wav` file name, so WhatsApp receives it as WAV audio instead of a
  generic `.bin` file.

## [0.5] - 2026-12-26

### Added

- Voxneat now appears in the Android Share menu: share a recorded audio file
  from WhatsApp, a recorder, or Files and it loads ready to clean.

### Fixed

- The whole single screen fits without scrolling, including the status line
  at the bottom, on any phone size.

## [0.4] - 2026-12-26

### Added

- Bilingual interface: ES | EN selector on the same screen, remembered on
  the phone and starting from the system language.

## [0.3] - 2026-12-26

### Changed

- Renamed from "Reportero Limpio" to **Voxneat**, a one-word English name
  checked against the Play Store. Cleaned files are saved to
  `Downloads/Voxneat`.

## [0.2] - 2026-12-26

### Added

- App icon: orange microphone with a turquoise waveform on night blue.
- Recent files, ready to reopen with one tap.

### Changed

- One single screen, no tabs and no recording: pick an already-recorded WAV
  and everything happens in place. WAV in, WAV out; the original is never
  touched.

## [0.1] - 2026-12-26

### Added

- First minimal test: pick a WAV file, clean the background noise on the
  phone with DeepFilterNet (offline, no account), listen to before/after,
  and share the cleaned WAV.
