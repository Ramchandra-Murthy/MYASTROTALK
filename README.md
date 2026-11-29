# MYASTROTALK (Android Studio — Kotlin & Jetpack Compose)

Astro-numerology Android application supporting Vedic (Sidereal) and Western (Tropical) calculations, North/South/East Indian Canvas charts, Lahiri/KP/Raman Ayanamsas, Keplerian orbital positions with delta-based retrograde detection, polar-aware Panchang & Rahu Kaal windows, Pythagorean & Chaldean numerology, and explainable reference-book / Bhavesha placement rules.

## Project Structure

- `gradle/libs.versions.toml`, `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`
- `app/src/main/java/com/myastrotalk/app/MainActivity.kt`
- `app/src/test/java/com/myastrotalk/app/WesternVedicAstroEngineTest.kt`
- `app/src/test/java/com/myastrotalk/app/BookRuleEngineTest.kt`

## Running Unit Tests (Windows)

```powershell
.\gradlew.bat testDebugUnitTest
```
