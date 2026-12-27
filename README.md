# AI Wordle

AI Wordle is an offline Android game: guess a five-letter AI or tech term in six tries. Solve the Daily puzzle to build your streak, or play unlimited Practice rounds without affecting your Daily stats. Each completed round unlocks a plain-English definition in the offline Glossary, including entries from Ashar's [AI & Tech Vocabulary](https://github.com/farooqashar/ai-portfolio/tree/main/p/ai-tech-vocabulary).

## Screenshots

| Daily gameplay | Definition and stats | Unlocked glossary |
| --- | --- | --- |
| <img src="docs/screenshots/gameplay.png" alt="Daily board with two scored guesses and colored keyboard" width="230"> | <img src="docs/screenshots/solved-definition.png" alt="Solved puzzle with its definition, example, streaks, and guess distribution" width="230"> | <img src="docs/screenshots/glossary.png" alt="Glossary with an unlocked vocabulary definition" width="230"> |

## Install on your Android phone

1. On an Android 8.0 or newer phone, open the [latest GitHub Release](https://github.com/farooqashar/ai-wordle-android/releases/latest).
2. Under **Assets**, download `ai-wordle-v*.apk`. You don't need the source code archives.
3. Tap the downloaded APK in your browser or in **Files → Downloads**. If Android blocks the install, open **Settings** from the prompt and enable **Allow from this source** for that browser or Files app.
4. Go back, tap **Install**, then tap **Open**. You can disable **Allow from this source** afterward.

If Android refuses to install a newer APK over an existing copy because the signing keys differ, uninstall the old copy first. Uninstalling erases local progress and streaks.

## Build from source

Install JDK 17 and Android SDK Platform 35, then run:

```sh
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Run tests

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

## Vocabulary sources

The eight tagged original terms come from Ashar's [AI & Tech Vocabulary](https://github.com/farooqashar/ai-portfolio/tree/main/p/ai-tech-vocabulary). The English guess list combines the app's vocabulary with five-letter entries from the public-domain [ENABLE word list](https://github.com/dolph/dictionary/blob/master/enable1.txt).
