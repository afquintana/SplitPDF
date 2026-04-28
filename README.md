# SplitPDF

Android app in Kotlin, Compose, MVVM, Clean Architecture, StateFlow, Coroutines and Hilt.

## Firebase

The app includes Firebase Analytics and Crashlytics dependencies plus a small analytics/crash reporter abstraction.
Add `app/google-services.json` from Firebase Console, then apply these plugins in `app/build.gradle.kts` when the project is registered:

```kotlin
id("com.google.gms.google-services")
id("com.google.firebase.crashlytics")
```

They are intentionally not applied by default so a fresh clone can build before Firebase project credentials exist.

## Licenses

The selected libraries use permissive licenses compatible with future ad-supported distribution:

- AndroidX, Compose, Hilt, Firebase: Apache 2.0
- PDFBox-Android: Apache 2.0

No test source sets or test libraries are included.
