rootProject.name = "system-app"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}

// Rules with no UI: tasks, timer, XP, habits, timetable model.
include(":core")
// Shared game look: colours, fonts, cards, buttons, top bar.
include(":ui")

// One module per feature.
include(":feature-todo")
include(":feature-timer")
include(":feature-timetable")
include(":feature-selfdev")
include(":feature-today")
include(":app-shared")
include(":app-android")

// One module per timetable. To ship a new timetable, add a module here and
// register it in TimetableRegistry. To retire one, remove both lines.
include(":timetables:courier")

// The apps.
include(":app-desktop")

// Saving to SQLite. The only module that knows about the database.
include(":data")
include("app-shared")
// The sync server: Java, Spring Boot, Postgres. Runs on the home server.
include(":sync-server")
