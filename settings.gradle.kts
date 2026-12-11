pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Gọi video ZEGOCLOUD: UIKit phát hành qua JitPack, SDK lõi (im.zego) ở kho Maven riêng của ZEGO.
        // Mỗi kho chỉ phục vụ đúng nhóm của nó để không ảnh hưởng các thư viện khác.
        maven {
            url = uri("https://jitpack.io")
            content { includeGroup("com.github.ZEGOCLOUD") }
        }
        maven {
            url = uri("https://storage.zego.im/maven")
            content { includeGroup("im.zego") }
        }
    }
}

rootProject.name = "CupidApp"
include(":app")
