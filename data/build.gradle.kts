plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKmpLibrary)
    alias(libs.plugins.sqldelight)
}

kotlin {
    jvm()
    android {
        namespace = "com.personalsystem.data"
        compileSdk = 37
        minSdk = 26
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core"))
            implementation(libs.sqldelight.runtime)
            api(libs.kotlinx.serialization.json)
        }
        jvmMain.dependencies {
            // The SQLite driver for the desktop. Android gets its own driver in phase 5.
            implementation(libs.sqldelight.sqlite.driver)
        }
        androidMain.dependencies {
            // Android's own SQLite driver. The desktop uses the JDBC one in jvmMain.
            implementation(libs.sqldelight.android.driver)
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
            // A snapshot of each schema version (1.db, 2.db, …), committed to git.
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            // The build fails if a migration doesn't turn the last snapshot into the current schema.
            verifyMigrations.set(true)
        }
    }
}