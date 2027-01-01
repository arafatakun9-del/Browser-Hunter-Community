pluginManagement {
    repositories {
        google()
        // Use the Google-hosted Maven Central mirror first to reduce transient
        // 429 responses from repo.maven.apache.org in CI. Keep Central as fallback.
        maven {
            name = "Google Maven Central mirror"
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Same artifact coordinates as Maven Central; Central remains fallback.
        maven {
            name = "Google Maven Central mirror"
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        mavenCentral()
    }
}
rootProject.name = "Browser Hunter"
include(":app")
