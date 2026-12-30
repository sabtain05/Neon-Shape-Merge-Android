# Changelog

All notable changes to **Neon Shape-Merge (Android — Pure Kotlin)** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.0.0] - 2026-12-30

### Added
- **100% Native Android App** in Kotlin & Jetpack Compose (`minSdk 26`, `targetSdk 35`) with zero bundled image, font, or audio assets.
- **Custom 2D Physics Engine** (`PhysicsEngine`): fixed-timestep (`1/120s`, 8 substeps) rigid-body circle solver with restitution, friction, rolling angular velocity, squash-and-stretch, merge flash, hitstop, screen shake, combo multipliers, Tier 10 **SUPERNOVA! (+10,000)**, and red-line overflow detection.
- **Procedural Neon Renderer** (`OrbRenderer` & `GameCanvas`): Jetpack Compose `Canvas` rendering a reactive `12×15` cyber-grid, 10-tier glowing neon orbs with rotating geometric glyphs, velocity-trailed particles, ghost aim guide, and the 10-tier Evolution Ring.
- **Procedural Audio & Haptics** (`AudioHapticService`): real-time Android `AudioTrack` PCM synthesizer paired with `VibrationEffect` haptics and persistent `SFX ON/OFF` toggle.
- **Deterministic Daily Challenge** (`Xoshiro128`): `UInt` PRNG seeded by UTC date (`YYYYMMDD`).
- **Live Global Network** (`NetworkService`): Firebase Realtime Database integration for Total Players, Classic & Daily Top 5 leaderboards, Next Rival tracker, username modal, and Live Merge Feed.
- **Local Persistence** (`StorageService`) & **Unit Tests** (`NeonShapeMergeTest`).
- **MIT License** (`LICENSE`).
