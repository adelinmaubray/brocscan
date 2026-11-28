package be.ami.maubray.brocscan.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import be.ami.maubray.brocscan.space_tutorial.cache.AppDatabase
import java.io.File

fun createJvmSqlDriver(path: String = DATABASE_NAME): SqlDriver {
    val isNewDatabase = !File(path).exists()
    val driver = JdbcSqliteDriver("jdbc:sqlite:$path")
    if (isNewDatabase) AppDatabase.Schema.create(driver)
    return driver
}
