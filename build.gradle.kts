// Top-level build file. Plugin versions are declared here and applied in :app.
plugins {
    // AGP 9.x has built-in Kotlin support; the kotlin-android plugin must not be applied.
    id("com.android.application") version "9.1.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.2.21" apply false
}
