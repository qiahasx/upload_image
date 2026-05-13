package com.example.upload

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.Database
import java.io.File
import java.util.Properties

class DatabaseDriverFactory {
    fun create(): SqlDriver {
        val databaseFile = File(System.getProperty("user.home"), ".upload_images/images.db")
        databaseFile.parentFile.mkdirs()
        val jdbcUrl = "jdbc:sqlite:${databaseFile.absolutePath}"
        return JdbcSqliteDriver(jdbcUrl, Properties(), Database.Schema)
    }
}
