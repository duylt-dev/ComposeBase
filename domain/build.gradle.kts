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
    /** Flow is part of the repository interfaces. */
    api(libs.kotlinx.coroutines.core)
    /** Annotations only: use cases are injectable without this module knowing about Hilt. */
    implementation(libs.javax.inject)
}
