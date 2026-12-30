# Neon Shape-Merge (Android — Pure Kotlin)

A **100% native Android** game built purely in **Kotlin & Jetpack Compose** — ported from [Neon Shape-Merge](https://github.com/sabtain05/Neon-Shape-Merge) with zero image, font, or audio assets.

## Features

- **100% Pure Kotlin & Jetpack Compose (Android 8.0+ / API 26+)**: Built natively with Compose `Canvas`, `AudioTrack`, `VibrationEffect`, `SharedPreferences`, and Coroutines.
- **Custom 2D Physics Engine**: Fixed-timestep (`1/120s`, 8 substeps) rigid-body circle solver with restitution, wall/floor friction, rolling angular velocity, squash-and-stretch deformation, hitstop, screen shake, combo multipliers, Tier 10 **SUPERNOVA! (+10,000)**, and instant red-line overflow detection.
- **100% Procedural Neon Graphics**: Compose `Canvas` rendering a reactive `12×15` cyber-grid with merge shockwaves, 10-tier glowing neon orbs with rotating geometric glyphs, velocity-trailed particles, ghost landing trajectory, and the 10-tier Evolution Ring.
- **Procedural AudioTrack Synth & Haptics**: Real-time 16-bit PCM sine/triangle synthesis (`AudioTrack`) for drop, swap, collision clinks, ascending pentatonic merge chimes, sub-bass punches, Supernova chords, and Game Over tones paired with `VibrationEffect` haptics.
- **Deterministic Daily Challenge**: Exact `UInt` `Xoshiro128` PRNG seeded by UTC date (`YYYYMMDD`) matching the web & iOS drop sequence.
- **Live Global Network**: Connects directly to the Neon Shape-Merge Firebase Realtime Database for live Total Players count, Classic & Daily Top 5 leaderboards, Next Rival tracker, and Live Merge Feed.

## Building & Running in Android Studio

1. Clone the repository:
   ```bash
   git clone https://github.com/sabtain05/Neon-Shape-Merge-Android.git
   ```
2. Open the folder in **Android Studio** (Ladybug / 2024.2+ with JDK 17).
3. Sync Gradle and press **Run** on an Android device or emulator (API 26+).
4. Run unit tests with `./gradlew test`.

---

**A Sabtain Ali production**
