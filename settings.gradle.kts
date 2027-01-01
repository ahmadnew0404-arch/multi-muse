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
rootProject.name = "MultiMuse"
include(":app")
// Aktifkan baris di bawah setelah menambahkan submodule ics-openvpn sebagai :vpnLib
// include(":vpnLib")
