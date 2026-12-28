plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    /** AGP 9 compiles Kotlin itself. Declared only to pin the Kotlin version on the build classpath. */
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.detekt)
}

val sourceModules = listOf("app", "data", "domain", "mock", "lint-rules")

/** One run over every module. The rules need no compiled classes, so it takes seconds. */
detekt {
    buildUponDefaultConfig = true
    config.setFrom("config/detekt/detekt.yml")
    source.setFrom(
        sourceModules.map { "$it/src" },
        sourceModules.map { "$it/build.gradle.kts" },
        "build.gradle.kts",
        "settings.gradle.kts",
    )
}

dependencies {
    detektPlugins(project(":lint-rules"))
    detektPlugins(libs.compose.rules.detekt)
    detektPlugins(libs.detekt.rules.ktlint)
}

/** Icons are vector XML, photos are WebP. Exceptions are listed in the allowlist, one path per line. */
val checkImages = tasks.register("checkImages") {
    group = "verification"
    description = "Fails on PNG, JPG or BMP files in res/ that are not in the allowlist."
    val images = files(
        listOf("app", "data").map { module ->
            fileTree("$module/src") { include("**/res/**/*.png", "**/res/**/*.jp*g", "**/res/**/*.bmp") }
        },
    )
    val allowlist = layout.projectDirectory.file("config/image-allowlist.txt").asFile
    val root = layout.projectDirectory.asFile
    inputs.files(images)
    inputs.file(allowlist)
    doLast {
        val allowed = allowlist.readLines().map(String::trim).filter { it.isNotEmpty() && !it.startsWith("#") }
        val rejected = images.files.map { it.relativeTo(root).invariantSeparatorsPath }.filterNot(allowed::contains)
        check(rejected.isEmpty()) {
            "Use vector XML for icons and WebP for photos, or add the path to config/image-allowlist.txt:\n" +
                rejected.joinToString("\n")
        }
    }
}

/** Everything a commit must pass. The pre-commit hook runs exactly this. */
tasks.register("gate") {
    group = "verification"
    description = "Lint, images, build and unit tests: what the pre-commit hook runs."
    dependsOn(
        "detekt",
        checkImages,
        ":lint-rules:checkGuardrails",
        ":app:lintDebug",
        ":app:assembleDebug",
        ":app:testDebugUnitTest",
        ":data:testDebugUnitTest",
        ":lint-rules:test",
    )
}

/** Runs with every app build, so a fresh clone gets the hook without a manual step. */
tasks.register<Exec>("installGitHooks") {
    group = "build setup"
    description = "Points git at scripts/git-hooks."
    val gitEntry = layout.projectDirectory.file(".git").asFile
    onlyIf("this is a git checkout") { gitEntry.exists() }
    commandLine("git", "config", "--local", "core.hooksPath", "scripts/git-hooks")
}
