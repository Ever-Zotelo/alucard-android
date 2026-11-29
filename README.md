# ALUCARD — Android Game (Work in Progress)

An Android application built with **Kotlin** in **Android Studio**, developed as a classroom project and currently in active development.

## Project Status

> **Work in Progress (WIP):** Core navigation, authentication flows, character selection, lobby/room screens, friends, settings, and local SQLite persistence are underway, while full gameplay mechanics are still being built.

## Current Features

- **Authentication & Onboarding:** Splash screen, login, registration (including recovery code and terms dialogs), and password reset flows.
- **Character Selection:** UI and view models for choosing characters and visual resources.
- **Lobby & Rooms:** Screens and flows for browsing/creating rooms, inviting friends, and managing lobby state.
- **Social & Profile:** Friends list and player profile views.
- **Settings & Feedback:** Game settings, audio playback, haptic feedback, localization support, and custom UI effects.
- **Local Persistence:** Local data stores and repositories backed by SQLite (`AlucardDatabase`).
- **Unit Tests:** Initial test suites covering domain rules, credential validation, and local account logic.

## Project Structure

```text
ALUCARD/
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/alucard/game/   # auth, characters, core, data, domain, friends, home, lobby, profile, settings
│       │   └── res/                     # layouts, drawables, fonts, audio (raw), navigation, values
│       └── test/                        # unit tests (domain & data)
├── gradle/
└── build.gradle.kts
