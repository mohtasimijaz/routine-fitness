<p align="center">
  <a href="https://routine-fitness-demo.netlify.app"><img src="docs/images/banner.webp" alt="Routine Fitness: personal workout and diet plans for home or gym" width="100%"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0 or newer">
  <img src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.2">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose with Material 3">
  <img src="https://img.shields.io/badge/unit%20tests-153-65A30D" alt="153 unit tests">
</p>

<p align="center">
  <b><a href="https://routine-fitness-demo.netlify.app">Try the live demo</a></b> in your browser. No download or sign-up.
</p>

Routine Fitness is an Android app that builds a workout plan and a matching diet plan around your goal, level, equipment and food choices. It works fully offline, in English and Urdu.

## Screenshots

<table>
  <tr>
    <td align="center" width="25%"><img src="docs/images/today.webp" alt="Today screen with the day's workout, walk and meals"><br><b>Today</b></td>
    <td align="center" width="25%"><img src="docs/images/plan.webp" alt="Plan screen with weekly workouts"><br><b>Plan</b></td>
    <td align="center" width="25%"><img src="docs/images/workout.webp" alt="Workout page with warm-up and main exercises"><br><b>Workout</b></td>
    <td align="center" width="25%"><img src="docs/images/player.webp" alt="Workout player on a timed warm-up exercise"><br><b>Workout player</b></td>
  </tr>
  <tr>
    <td align="center" width="25%"><img src="docs/images/exercise.webp" alt="Exercise guide with steps and common mistakes"><br><b>Exercise guide</b></td>
    <td align="center" width="25%"><img src="docs/images/diet.webp" alt="Diet screen with daily calories, macros and meals"><br><b>Diet</b></td>
    <td align="center" width="25%"><img src="docs/images/meal.webp" alt="Meal page with portion, macros and ingredients"><br><b>Meal</b></td>
    <td align="center" width="25%"><img src="docs/images/progress.webp" alt="Progress screen with streak and badges"><br><b>Progress</b></td>
  </tr>
</table>

### Dark mode

<img src="docs/images/dark-mode.webp" alt="Today, workout player, diet and progress screens in dark mode" width="100%">

<sub>Screenshots are from the web demo, which recreates the app's screens with sample data.</sub>

## Features

**Workouts**
- Plans from 1 to 52 weeks to lose weight, build muscle or stay fit, at home, in the gym or both
- 82 exercises with step-by-step guides and common mistakes
- Guided player with set and rest timers, pause and resume

**Diet**
- 116 Pakistani and international meals: vegetarian, vegetarian with eggs, or non-vegetarian
- Portions and ingredient amounts sized to your daily calorie target
- One-tap meal swaps

**Progress**
- Streaks, badges and a weight chart
- Calorie check that adjusts your target from your weight trend
- Shareable picture when you finish a workout

**App**
- English and Urdu, with full right-to-left layout
- Light and dark themes, metric and imperial units
- Workout-day reminders
- No account and no internet permission: your data is stored on your phone

## Tech stack

| Area | Used |
|---|---|
| Language | Kotlin 2.2 |
| Interface | Jetpack Compose, Material 3, Navigation Compose |
| Storage | Room, SharedPreferences |
| Reminders | AlarmManager |
| Tests | JUnit 4 |
| Build | Gradle with version catalog, KSP, R8 |
| Android versions | minimum SDK 26 (Android 8.0), target SDK 37 |

## Project structure

```
app/src/main/java/io/github/mohtasimijaz/routinefitness/
├── data/       exercise and meal libraries, profile, settings, Room database
├── domain/     plan generator, nutrition, workout player rules, progress
├── i18n/       language switching and right-to-left support
├── reminder/   workout reminders
└── ui/         screens, components and theme
```

## Build and run

You need a recent Android Studio with Android SDK 37.

1. Clone the repository and open it in Android Studio.
2. Let Gradle sync, then press **Run** on a phone or emulator with Android 8.0 or newer.

From the command line:

```bash
./gradlew assembleDebug        # build the debug APK
./gradlew testDebugUnitTest    # run the unit tests
```

## Credits

- Photos: [Pexels](https://www.pexels.com), with every photographer listed in [PHOTO_CREDITS.md](PHOTO_CREDITS.md)
- Food values: [USDA FoodData Central](https://fdc.nal.usda.gov) (SR Legacy)
- Fonts: Plus Jakarta Sans and Noto Nastaliq Urdu, under the [SIL Open Font License](app/src/main/assets/licenses)

<sub>Routine Fitness gives general fitness guidance and is not medical advice.</sub>
