plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "com.personalsystem.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.personalsystem.system"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = providers.gradleProperty("appVersion").getOrElse("0.0.0")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":app-shared"))
    implementation(project(":core"))
    implementation(project(":data"))
    implementation(libs.androidx.activity.compose)
}
