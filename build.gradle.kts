import com.android.build.gradle.LibraryExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.gradle.api.tasks.compile.JavaCompile

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ktlint) apply false
}

tasks.register("assembleDebug") {
    dependsOn(":app:assembleDebug")
}

tasks.register("testDebugUnitTest") {
    dependsOn(
        ":core:model:test",
        ":core:domain:test",
        ":core:network:test",
        ":core:data:testDebugUnitTest",
        ":core:designsystem:testDebugUnitTest",
        ":feature:onboarding:testDebugUnitTest",
        ":feature:home:testDebugUnitTest",
        ":feature:controls:testDebugUnitTest",
        ":feature:settings:testDebugUnitTest",
        ":app:testDebugUnitTest",
    )
}

tasks.register("ktlintCheck") {
    dependsOn(subprojects.map { "${it.path}:ktlintCheck" })
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    plugins.withId("com.android.library") {
        extensions.configure<LibraryExtension> {
            compileSdk = 35
            buildToolsVersion = "35.0.0"
            defaultConfig {
                minSdk = 26
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
            testOptions {
                unitTests.isIncludeAndroidResources = true
            }
        }
    }

    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    tasks.withType<JavaCompile>().configureEach {
        sourceCompatibility = "17"
        targetCompatibility = "17"
    }
}
