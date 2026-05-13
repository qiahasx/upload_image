package com.example.upload

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.Database
import java.io.File
import java.sql.DriverManager
import java.util.Properties

class DatabaseDriverFactory {
    fun create(): SqlDriver {
        val databaseFile = File(System.getProperty("user.home"), ".upload_images/images.db")
        databaseFile.parentFile.mkdirs()
        val jdbcUrl = "jdbc:sqlite:${databaseFile.absolutePath}"
        ensureSha256Column(jdbcUrl)
        return JdbcSqliteDriver(jdbcUrl, Properties(), Database.Schema)
    }

    private fun ensureSha256Column(jdbcUrl: String) {
        DriverManager.getConnection(jdbcUrl).use { connection ->
            val hasSha256Column = connection.createStatement().use { statement ->
                statement.executeQuery("PRAGMA table_info(image_entry)").use { resultSet ->
                    var found = false
                    while (resultSet.next()) {
                        if (resultSet.getString("name") == "sha256") {
                            found = true
                        }
                    }
                    found
                }
            }
            if (!hasSha256Column) {
                connection.createStatement().use { statement ->
                    statement.execute("ALTER TABLE image_entry ADD COLUMN sha256 TEXT")
                }
            }
        }
    }
}
