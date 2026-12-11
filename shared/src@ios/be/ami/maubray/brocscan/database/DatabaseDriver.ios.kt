package be.ami.maubray.brocscan.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import be.ami.maubray.brocscan.AppDatabase
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Singleton

fun createIosSqlDriver(): SqlDriver = NativeSqliteDriver(AppDatabase.Schema, DATABASE_NAME)

@Module
@Configuration
class IosDatabaseModule {
    @Singleton
    fun provideSqlDriver(): SqlDriver = createIosSqlDriver()
}
