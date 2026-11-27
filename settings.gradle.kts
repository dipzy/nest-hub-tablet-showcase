pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        val homeSdkMaven = file("third_party/home-sdk-maven")
        if (homeSdkMaven.exists()) {
            maven { url = homeSdkMaven.toURI() }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "NestHubTablet"
include(":app")