package be.ami.maubray.brocscan.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import be.ami.maubray.brocscan.space_tutorial.cache.AppDatabase

fun createIosSqlDriver(): SqlDriver = NativeSqliteDriver(AppDatabase.Schema, DATABASE_NAME)
