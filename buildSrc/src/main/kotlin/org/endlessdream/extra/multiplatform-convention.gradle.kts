package org.endlessdream.extra

import java.security.MessageDigest
import java.util.HexFormat
import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    `java-library`
}

// use `-Dplatform=[platform]` or change this value to set the target platform for the jar
// Available platforms:
//    "windows", "linux", "macos"
val platform = System.getProperty("platform") ?: "windows"

// use `-Darch=[arch]` or change this value to set the target arch for the jar
// Available arch:
//    "x86-64", "aarch64"
// Defauls to x86-64
val arch = System.getProperty("arch") ?: "x86-64"

val backbeatSdk = extensions.getByType<VersionCatalogsExtension>().named("libs").findLibrary("backbeat-sdk").get()
val backbeatSdkVersion = backbeatSdk.get().versionConstraint.requiredVersion
val backbeatClassifier = "$platform-$arch"
val backbeatNativeSha256 = mapOf(
    "windows-x86-64" to "619d6c9dbf7f2c05e76fb78500a7001e950306892bfd6ff94551a27d506b4dd7",
    "macos-x86-64" to "8a0a0ab44b1099a49f1439a36bde6870517c7340a80e918fecbaa94f0d3ec890",
    "macos-aarch64" to "d4561e6d7f752928e2b50bc0b5e3e2a6674bf2db2369c56f4171d6c8ff3f9dc8",
    "linux-x86-64" to "3b8fd6b597726ab040936b28bc4c6690a08ed04475915b92226540d215cc28f2",
    "linux-aarch64" to "50f925e3a52a0f799b74296396980088ba458dea798319d1cfc61b8c1a3bf8d3",
)[backbeatClassifier] ?: throw GradleException("Backbeat SDK $backbeatSdkVersion does not support $backbeatClassifier")

val backbeatJavaSha256 = "96cebe81c21f6aa0c6ef6c382035185625f1b0de0ebde7f4f7c23538eb0679fc"

val verifyBackbeatSdk by tasks.registering {
    val expected = mapOf(
        "backbeat-java-sdk-$backbeatSdkVersion.jar" to
            backbeatJavaSha256,
        "backbeat-java-sdk-$backbeatSdkVersion-$backbeatClassifier.jar" to backbeatNativeSha256,
    )
    inputs.files(configurations.named("runtimeClasspath"))

    doLast {
        val artifacts = configurations.getByName("runtimeClasspath").files.associateBy { it.name }
        expected.forEach { (name, expectedSha256) ->
            val artifact = artifacts[name] ?: throw GradleException("Backbeat SDK artifact is missing: $name")
            val actualSha256 = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(artifact.readBytes())
            )
            if (actualSha256 != expectedSha256) {
                throw GradleException(
                    "SHA-256 mismatch for $name: expected $expectedSha256, got $actualSha256"
                )
            }
        }
    }
}

tasks.compileJava {
    dependsOn(verifyBackbeatSdk)
}

tasks {
    register<Copy>("resolveRuntimeClasspath") {
        from(configurations.runtimeClasspath)
        into(layout.buildDirectory.dir("runtimeClasspath"))
    }
}

configurations.matching {
    it.name.endsWith("runtimeClasspath", ignoreCase = true)
}.configureEach {
    attributes {
        attribute(OperatingSystemFamily.OPERATING_SYSTEM_ATTRIBUTE, objects.named(platform))
        attribute(MachineArchitecture.ARCHITECTURE_ATTRIBUTE, objects.named(arch))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
    }
}

configurations.all {
    afterEvaluate {
        if (isCanBeResolved) {
            attributes.attribute(platformModified, true)
        }
    }
}

val artifactType = Attribute.of("artifactType", String::class.java)
val platformModified = Attribute.of("platformModified", Boolean::class.javaObjectType)

dependencies {
    implementation(backbeatSdk)
    runtimeOnly(variantOf(backbeatSdk) { classifier(backbeatClassifier) })

    attributesSchema {
        attribute(platformModified)
    }
    artifactTypes.getByName("jar") {
        attributes.attribute(platformModified, false)
    }
    registerTransform(PlatformFilter::class) {
        from.attribute(platformModified, false).attribute(artifactType, "jar")
        to.attribute(platformModified, true).attribute(artifactType, "jar")

        parameters {
            platformString = platform
            archString = arch
        }
    }
    components {
        // javacv does not make it easy to exclude these items in gradle, so a componentmetadata rule is as good
        // as it's going to get.
        withModule("org.bytedeco:javacv") {
            allVariants {
                withDependencies {
                    removeAll {
                        it.module.name in listOf(
                                "artoolkitplus",
                                "ffmpeg",
                                "flandmark",
                                "flycapture",
                                "ibfreenect2",
                                "leptonica",
                                "libdc1394",
                                "libfreenect",
                                "libfreenect2",
                                "librealsense",
                                "librealsense2",
                                "openblas",
                                "opencv",
                                "tesseract",
                                "videoinput",
                                "artoolkitplus-platform",
                                "ffmpeg-platform",
                                "flandmark-platform",
                                "flycapture-platform",
                                "ibfreenect2-platform",
                                "leptonica-platform",
                                "libdc1394-platform",
                                "libfreenect-platform",
                                "libfreenect2-platform",
                                "librealsense-platform",
                                "librealsense2-platform",
                                "openblas-platform",
                                "opencv-platform",
                                "tesseract-platform",
                                "videoinput-platform"
                        )
                    }
                }
            }
        }
        withModule<FFmpegRule>("org.bytedeco:javacpp")
        withModule<FFmpegRule>("org.bytedeco:ffmpeg")
    }
    components {

    }
}
