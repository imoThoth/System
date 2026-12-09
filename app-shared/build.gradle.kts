plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKmpLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm()
    android {
        namespace = "com.personalsystem.app"
        compileSdk = 37
        minSdk = 26
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.ktor.client.core)
            implementation(project(":core"))
            implementation(project(":data"))
            implementation(project(":ui"))
            implementation(project(":feature-todo"))
            implementation(project(":feature-timer"))
            implementation(project(":feature-timetable"))
            implementation(project(":feature-selfdev"))
            implementation(project(":feature-today"))
            implementation(project(":timetables:courier"))
        }
        // The engine that actually does HTTP. HttpClient() finds it on its own.
        jvmMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.ktor.client.mock)
        }
    }
}

// The contract tests read sync-contract/samples, so rerun them when the contract changes.
tasks.withType<Test>().configureEach {
    inputs.dir("../sync-contract")
}