import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm()

    sourceSets {
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(project(":core"))
            implementation(project(":data"))
            implementation(project(":ui"))
            implementation(project(":feature-todo"))
            implementation(project(":feature-timer"))
            implementation(project(":feature-timetable"))
            implementation(project(":feature-selfdev"))
            implementation(project(":feature-today"))
            implementation(project(":timetables:courier"))
            implementation(project(":app-shared"))
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.personalsystem.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Deb)
            modules("java.instrument", "java.sql", "jdk.unsupported")
            packageName = "system-app"
            packageVersion = providers.gradleProperty("appVersion").get()
            description = "To-do list, learning timetables, a task timer and self development in one system."
            vendor = "System"
            linux {
                shortcut = true
                menuGroup = "Office"
                appCategory = "Office"
            }
        }
    }
}
