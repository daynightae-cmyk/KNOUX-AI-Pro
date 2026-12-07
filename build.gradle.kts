plugins {
    id("com.android.application") version "8.9.3" apply false
    id("org.jetbrains.kotlin.android") version "2.1.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0" apply false
    id("androidx.room") version "2.7.2" apply false
    id("com.google.devtools.ksp") version "2.1.0-1.0.29" apply false
}

// There is deliberately no com.google.gms.google-services and no
// firebase-crashlytics-gradle plugin on this classpath. See the note at the top
// of app/build.gradle.kts for why, and what a reintroduction would cost in the
// Play Console (advertising-ID declaration, Data safety "Device or other IDs").
