import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly(libs.detekt.api)

    testImplementation(libs.detekt.test)
    testImplementation(libs.junit)
}

fun registerProjectCheck(name: String, mode: String, about: String) = tasks.register<JavaExec>(name) {
    group = "verification"
    description = about
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "pion.tech.composebase.lint.guard.MainKt"
    args(rootDir.path, mode)
}

registerProjectCheck("checkGuardrails", "gate", "Fails on switched-off checks, missing tests, secrets and permissions.")
registerProjectCheck("checkStoreReady", "store", "Fails while mock data, draft texts or sample addresses are left.")
