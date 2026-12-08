PHASE 23 --- APK, AAB, KEYSTORE SECURITY AND CI RELEASE PIPELINE

-   Configure Android release builds using Gradle tasks:
    -   Generate debug APK via `./gradlew :app:assembleDebug`.
    -   Generate optimized release APK via
        `./gradlew :app:assembleRelease` when signing configuration is
        provided.
    -   Generate Android App Bundle (AAB) via
        `./gradlew :app:bundleRelease`.
-   Configure CI/CD build pipelines (`.github/workflows/aivo-ci.yml`,
    GitHub Actions, and Codemagic compatibility) with Java 17 to
    automatically build and upload APK and AAB artifacts.
-   Configure application versioning (`versionCode` and `versionName`).
-   Protect release signing keystore (`.jks`), `KEYSTORE_BASE64`,
    `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` strictly through
    encrypted CI secrets or environment variables---never commit
    keystores or passwords into source code or git repositories.
-   Verify generated APK and AAB artifacts and document installation and
    release procedures.
-   Do not claim release signing succeeded unless verified.