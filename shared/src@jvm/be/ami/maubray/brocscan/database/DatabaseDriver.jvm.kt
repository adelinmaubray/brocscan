package be.ami.maubray.brocscan.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import be.ami.maubray.brocscan.AppDatabase
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Singleton
import java.io.File

fun createJvmSqlDriver(path: String = DATABASE_NAME): SqlDriver {
    val isNewDatabase = !File(path).exists()
    val driver = JdbcSqliteDriver("jdbc:sqlite:$path")
    if (isNewDatabase) AppDatabase.Schema.create(driver)
    return driver
}

@Module
@Configuration
class JvmDatabaseModule {
    @Singleton
    fun provideSqlDriver(): SqlDriver = createJvmSqlDriver()
}
