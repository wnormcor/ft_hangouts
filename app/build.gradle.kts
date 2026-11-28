// файл app/build.gradle.kts: настройки сборки приложения
// внешних библиотек нет: задание запрещает
// подключаем плагины, версии заданы в корневом файле
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    // пакет для сгенерированного класса R
    namespace = "com.wnormcor.fthangouts"
    // версия Android SDK, с которой компилируем
    compileSdk = 36

    defaultConfig {
        // уникальное имя приложения на устройстве
        applicationId = "com.wnormcor.fthangouts"
        // самый старый Android: 12, первая версия с PhoneNumberUtils.areSamePhoneNumber (см. Db.kt)
        minSdk = 31
        // версия Android, под поведение которой проверено приложение
        targetSdk = 34
        // номер сборки
        versionCode = 1
        // версия для человека
        versionName = "1.0"
    }

    // уровень Java 17
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// байт-код Kotlin тоже для Java 17
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

