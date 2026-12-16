pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Airplane Mode Games"
include(":app")
include(":i18n")
include(":ads")
include(":games:okey")
include(":games:tavla")
include(":games:dirtyseven")
include(":games:minesweeper")
include(":games:sudoku")
include(":games:battleship")
