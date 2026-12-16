// Android adaptation of the original design by Jesse C. Hale.
// https://github.com/JesseCHale/HaleHound-ASCII-Tree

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
        google()
        mavenCentral()
    }
}
rootProject.name = "AsciiSpruce"
include(":app")
