package be.ami.maubray.brocscan.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import be.ami.maubray.brocscan.AppDatabase
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

fun createAndroidSqlDriver(context: Context): SqlDriver =
    AndroidSqliteDriver(AppDatabase.Schema, context, DATABASE_NAME)

@Module
@Configuration
class AndroidDatabaseModule {
    @Singleton
    fun provideSqlDriver(@Provided context: Context): SqlDriver = createAndroidSqlDriver(context)
}
