pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // PREFER_SETTINGS keeps project-level repository injection (for example a
    // machine-wide mirror init script) from breaking configuration, while all
    // dependencies still resolve through the repositories declared here.
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Veyra"
include(":app")
