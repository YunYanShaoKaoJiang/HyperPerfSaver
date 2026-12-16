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
        // de.robv.android.xposed:api:82 is only served from the legacy JCenter mirror
        maven("https://maven.aliyun.com/repository/jcenter")
    }
}

rootProject.name = "HyperPerfSaver"
include(":app")
