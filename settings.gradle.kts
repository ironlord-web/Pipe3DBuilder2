pluginManagement {
    repositories {
        google()
        maven { url = uri("https://googleapis.com") }
        maven { url = uri("https://maven.org") }
        mavenCentral()
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.android.application") {
                useModule("com.android.tools.build:gradle:${requested.version}")
            }
            if (requested.id.id == "org.jetbrains.kotlin.android") {
                useModule("org.jetbrains.kotlin:kotlin-gradle-plugin:${requested.version}")
            }
        }
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { url = uri("https://googleapis.com") }
        maven { url = uri("https://maven.org") }
        mavenCentral()
    }
}
rootProject.name = "Pipe3DBuilder"
include(":app")
