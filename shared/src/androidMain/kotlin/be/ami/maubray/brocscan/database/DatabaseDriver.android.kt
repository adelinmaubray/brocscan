package be.ami.maubray.brocscan.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import be.ami.maubray.brocscan.space_tutorial.cache.AppDatabase

fun createAndroidSqlDriver(context: Context): SqlDriver =
    AndroidSqliteDriver(AppDatabase.Schema, context, DATABASE_NAME)
