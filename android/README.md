# AIVO Android Platform

The Android application currently lives in `app/` and is built with Kotlin, Jetpack Compose, Java 17, and Android Gradle Plugin. Keep platform UI and Android-only APIs inside this boundary. Shared domain contracts must not depend on Android framework classes.


## Backend status integration

The Android home screen performs a read-only request to `GET /api/v1/status` when `AIVO_API_BASE_URL` is supplied at build time.

Configure the URL without committing credentials:

```sh
./gradlew -PAIVO_API_BASE_URL=https://your-api.example :app:assembleDebug
```

Alternatively set the `AIVO_API_BASE_URL` environment variable in the build environment. The configured value must be an HTTPS base URL. Clear-text HTTP is accepted only for loopback development builds. Do not put the internal `AIVO_SERVICE_TOKEN`, OAuth secrets, or user tokens into the Android build configuration. The mobile client calls only the public capability-status endpoint.


## Android secure-storage verification

The Android Keystore AES-GCM adapter is covered by an instrumentation round-trip test in `app/src/androidTest/`. The standard push CI always runs JVM tests and assembles the debug APK; the emulator instrumentation test is available through an explicit `workflow_dispatch` run to avoid delaying every normal push build.
