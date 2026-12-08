pluginManagement {
    repositories {
        mavenCentral()
        maven {
            url = uri("https://plugins.gradle.org/m2/")
        }
        maven(url = "https://oss.sonatype.org/content/repositories/snapshots/")
        maven(url = "https://oss.sonatype.org/content/repositories/releases/")
        gradlePluginPortal()
        google()
    }
}

plugins {
    id("com.gradle.enterprise") version "3.16"
}

gradleEnterprise {
    if (System.getenv("CI") != null) {
        buildScan {
            publishAlways()
            termsOfServiceUrl = "https://gradle.com/terms-of-service"
            termsOfServiceAgree = "yes"
        }
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()

        flatDir {
            dirs(rootDir.resolve("lib"))
        }
        maven(url = "https://jitpack.io")
        exclusiveContent {
            forRepository {
                ivy {
                    url = uri("https://github.com/zkldi/backbeat/releases/download")
                    patternLayout {
                        artifact("v[revision]/[artifact]-[revision](-[classifier]).[ext]")
                    }
                    metadataSources { artifact() }
                }
            }
            filter { includeGroup("ac.backbeat.release") }
        }
    }
}

include("core")

