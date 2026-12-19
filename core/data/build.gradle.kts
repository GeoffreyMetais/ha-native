plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "ha.homenative.core.data"
}

dependencies {
    api(project(":core:domain"))
    implementation(libs.coroutines.android)
    implementation(libs.androidx.core)
    implementation(libs.datastore.preferences)
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.turbine)
}
