# B3.7 GitHub Actions verification

This archive includes the B3.5–B3.6 project plus `.github/workflows/b37-unit-tests.yml`.

1. Create a **private**, empty GitHub repository `Ramchandra-Murthy/MYASTROTALK` with a `main` branch containing only an initial README (or otherwise initialize main).
2. Create `verify/b3.7-pancha-mahapurusha-tests` from main.
3. Add this archive's extracted files to the **verification branch only** (do not commit the ZIP itself as the Android source tree).
4. The push should trigger GitHub Actions. Open Actions > B3.7 Unit Test Verification and inspect the outcome and report artifact.
5. Do not merge until the 29 test methods actually execute and pass, with no changes to MainActivity.kt or BookRuleEngine.

This package has not been pushed, built with Gradle, or run in GitHub Actions. No Gradle wrapper is bundled; the workflow provisions Gradle 9.1.0.
