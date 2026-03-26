// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    // These plugins are applied to all modules, so they should be defined here
    // with 'apply false'
    id("com.android.application") version "8.13.1" apply false // Use a stable AGP version
    id("org.jetbrains.kotlin.android") version "1.9.22" apply false // Use a stable Kotlin version
    id("com.google.dagger.hilt.android") version "2.51.1" apply false // Hilt plugin
}
