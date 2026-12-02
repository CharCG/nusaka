## Stacks

Kotlin, Jetpack Compose (Material 3), Hilt, Retrofit, DataStore, WorkManager.

## Structure

```
com.nusaka.app
├── data        remote (Retrofit API, DTOs), local (DataStore), fake (sample data), repositories
├── domain      models and repository interfaces
├── di          Hilt modules
├── worker      daily reminder (WorkManager)
└── ui
    ├── common      shared components, Garu animations, skeletons
    ├── feature     auth, onboarding, home, lesson, story, mission, leaderboard, profile, shop, splash
    ├── navigation  nav graph and transitions
    └── theme       colors, type, dimensions
```

UI depends on `domain`; `data` implements the `domain` interfaces.
