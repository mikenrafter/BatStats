pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://jitpack.io") { content { includeGroup("com.github.MuntashirAkon.spake2-java") } }
        maven { url = uri("libs/m2"); content { includeGroup("io.github.mikenrafter.selfadb") } }
        google()
        mavenCentral()
    }
}
rootProject.name = "BatStats"
include(":app")