plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// The release version, like 0.7.0, becomes Android's versionCode 700: it must go up with every release.
val appVersion = providers.gradleProperty("appVersion").getOrElse("0.0.1")
val appVersionCode = appVersion.substringBefore("-").split(".").map { it.toInt() }
    .let { (major, minor, patch) -> major * 10_000 + minor * 100 + patch }

// The signing key: environment variables in CI, ~/.gradle/gradle.properties on your laptop. Never in git.
fun secret(env: String, prop: String) = providers.environmentVariable(env).orElse(providers.gradleProperty(prop))
val keystore = secret("SIGNING_KEYSTORE", "signing.keystore")

android {
    namespace = "com.personalsystem.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.personalsystem.system"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersion
    }

    signingConfigs {
        create("release") {
            if (keystore.isPresent) {
                storeFile = file(keystore.get())
                storePassword = secret("SIGNING_STORE_PASSWORD", "signing.storePassword").get()
                keyAlias = secret("SIGNING_KEY_ALIAS", "signing.keyAlias").get()
                keyPassword = secret("SIGNING_KEY_PASSWORD", "signing.keyPassword").get()
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (keystore.isPresent) signingConfigs.getByName("release") else null
            isMinifyEnabled = false
        }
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
