plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.sqldelight)
}

kotlin {
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core"))
            implementation(libs.sqldelight.runtime)
        }
        jvmMain.dependencies {
            // The SQLite driver for the desktop. Android gets its own driver in phase 5.
            implementation(libs.sqldelight.sqlite.driver)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

sqldelight {
    databases {
        create("SystemDatabase") {
            packageName.set("com.personalsystem.data.db")
        }
    }
}