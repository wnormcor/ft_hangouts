// файл build.gradle.kts: версии плагинов сборки для всего проекта
plugins {
    // сборка Android-приложения
    id("com.android.application") version "8.13.1" apply false
    // компиляция Kotlin
    id("org.jetbrains.kotlin.android") version "2.2.20" apply false
}
