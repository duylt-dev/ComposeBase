import java.util.Properties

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

/** Dolphin-Ads is a private JitPack package: without the token no module of the app can be built. */
val jitpackToken: String =
    Properties()
        .apply { File(rootDir, "local.properties").takeIf(File::exists)?.inputStream()?.use(::load) }
        .getProperty("authToken")
        .orEmpty()
        .ifBlank { System.getenv("JITPACK_TOKEN").orEmpty() }

require(jitpackToken.isNotBlank()) {
    "Missing JitPack token: add authToken=... to local.properties, or set JITPACK_TOKEN."
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        /** Exclusive both ways, so no other repository can slip in a library under one of these names. */
        exclusiveContent {
            forRepository { maven("https://artifact.bytedance.com/repository/pangle/") }
            filter { includeGroup("com.pangle.global") }
        }
        exclusiveContent {
            forRepository { maven("https://dl-maven-android.mintegral.com/repository/mbridge_android_sdk_oversea") }
            filter { includeGroup("com.mbridge.msdk.oversea") }
        }
        exclusiveContent {
            forRepository {
                maven("https://jitpack.io") { credentials { username = jitpackToken } }
            }
            filter {
                includeGroup("com.github.piontech96")
                includeGroup("com.github.hantrungkien")
            }
        }
    }
}

rootProject.name = "ComposeBase"

include(":app")
include(":domain")
include(":data")
include(":mock")
include(":lint-rules")
