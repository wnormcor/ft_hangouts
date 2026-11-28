// файл settings.gradle.kts: из каких частей состоит проект и откуда брать инструменты сборки
// откуда скачиваются плагины Gradle
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
// откуда скачиваются зависимости, другие источники в модулях запрещены
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
// название проекта
rootProject.name = "ft_hangouts"
// единственный модуль
include(":app")
