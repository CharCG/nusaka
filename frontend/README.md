## Stacks

Kotlin, Jetpack Compose (Material 3), Hilt, Retrofit, DataStore, WorkManager.

## Configuration

Copy `local.properties.example` to `local.properties` and set:
- `sdk.dir` (auto-managed by Android Studio)
- `nusaka.baseUrl` (defaults to `http://localhost:3000/api/`)

With `localhost:3000` on an emulator or USB device, run `adb reverse tcp:3000 tcp:3000` (or set `nusaka.baseUrl=http://10.0.2.2:3000/api/` for emulator without `adb reverse`).

## Structure

```
com.nusaka.app
├── data        remote (Retrofit API, DTOs, mappers), local (DataStore, AES-GCM token crypto), audio (TTS), repository implementations
├── domain      models, rules, and repository interfaces
├── di          Hilt NetworkModule & RepositoryModule
├── worker      daily reminder (WorkManager)
└── ui
    ├── common      shared components, Garu animations, skeletons
    ├── feature     auth, onboarding, home, lesson, story, mission, leaderboard, profile, shop, splash
    ├── navigation  nav graph and transitions
    └── theme       colors, type, dimensions
```

UI depends on `domain`; `data` implements the `domain` interfaces.
