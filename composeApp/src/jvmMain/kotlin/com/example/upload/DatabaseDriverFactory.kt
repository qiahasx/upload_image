package com.example.upload

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.sql.DriverManager
import java.util.Properties

class DatabaseDriverFactory {
    fun create(): SqlDriver {
        val databaseFile = File(System.getProperty("user.home"), ".upload_images/images.db")
        databaseFile.parentFile.mkdirs()
        val jdbcUrl = "jdbc:sqlite:${databaseFile.absolutePath}"
        ensureSchema(jdbcUrl)
        return JdbcSqliteDriver(jdbcUrl, Properties())
    }

    private fun ensureSchema(jdbcUrl: String) {
        DriverManager.getConnection(jdbcUrl).use { connection ->
            connection.createStatement().use { statement ->
                statement.execute(
                    """
                    CREATE TABLE IF NOT EXISTS image_entry (
                        id TEXT NOT NULL PRIMARY KEY,
                        local_path TEXT NOT NULL,
                        url TEXT NOT NULL,
                        original_name TEXT NOT NULL,
                        sha256 TEXT,
                        created_at INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }
    }
}
