package be.ami.maubray.brocscan.database

import app.cash.sqldelight.ColumnAdapter
import app.cash.sqldelight.adapter.primitive.IntColumnAdapter
import app.cash.sqldelight.db.SqlDriver
import be.ami.maubray.brocscan.AppDatabase
import be.ami.maubray.brocscan.Entry
import be.ami.maubray.brocscan.Spot
import kotlinx.datetime.LocalDateTime
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

const val DATABASE_NAME = "brocscan.db"

private val localDateTimeColumnAdapter = object : ColumnAdapter<LocalDateTime, String> {
	override fun decode(databaseValue: String): LocalDateTime = LocalDateTime.parse(databaseValue)
	override fun encode(value: LocalDateTime): String = value.toString()
}

@Singleton
class BrocDatabase(@Provided driver: SqlDriver) {
	val database = AppDatabase(
		driver = driver,
		entryAdapter = Entry.Adapter(
			totalAdapter = IntColumnAdapter,
			scannedAdapter = IntColumnAdapter
		),
		spotAdapter = Spot.Adapter(scannedAdapter = localDateTimeColumnAdapter)
	)
}
