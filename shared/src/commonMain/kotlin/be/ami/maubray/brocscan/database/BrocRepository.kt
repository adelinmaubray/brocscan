package be.ami.maubray.brocscan.database

import app.cash.sqldelight.ColumnAdapter
import app.cash.sqldelight.adapter.primitive.IntColumnAdapter
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.db.SqlDriver
import be.ami.maubray.brocscan.AppDatabase
import be.ami.maubray.brocscan.Entry
import be.ami.maubray.brocscan.Spot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.time.Clock

const val DATABASE_NAME = "brocscan.db"

private val localDateTimeColumnAdapter = object : ColumnAdapter<LocalDateTime, String> {
	override fun decode(databaseValue: String): LocalDateTime = LocalDateTime.parse(databaseValue)
	override fun encode(value: LocalDateTime): String = value.toString()
}

@Singleton
class BrocRepository(@Provided driver: SqlDriver) {
	private val database = AppDatabase(
		driver = driver,
		entryAdapter = Entry.Adapter(
			totalAdapter = IntColumnAdapter,
			scannedAdapter = IntColumnAdapter
		),
		spotAdapter = Spot.Adapter(scannedAdapter = localDateTimeColumnAdapter)
	)
	private val entryQueries = database.entryQueries
	private val spotQueries = database.spotQueries

	fun getAllEntries(): List<Entry> = entryQueries.selectAllEntries().executeAsList()

	fun observeAllEntries(): Flow<List<Entry>> = entryQueries.selectAllEntries().asFlow().mapToList(Dispatchers.IO)

	fun countEntries(): Long = entryQueries.countEntries().executeAsOne()

	fun getEntry(id: String): Entry? = entryQueries.selectEntryById(id).executeAsOneOrNull()
	
	fun addEntries(entries: List<Entry>) {
		spotQueries.transaction {
			entries.forEach { entry ->
				entryQueries.insertEntry(
					id = entry.id,
					total = entry.total,
					scanned = entry.scanned
				)
			}
		}
	}
	
	fun updateScannedTotal(id: String) {
		val currentScanned = entryQueries.selectEntryById(id).executeAsOneOrNull()?.scanned ?: 0
		entryQueries.updateEntryScanned(currentScanned + 1, id)
	}

	fun updateEntryTotal(id: String, total: Int) {
		entryQueries.updateEntryTotal(total, id)
	}

	fun removeAllEntries() {
		entryQueries.removeAllEntries()
	}

	fun getAllSpots(): List<Spot> = spotQueries.selectAllSpots().executeAsList()

	fun countSpots(): Long = spotQueries.countSpots().executeAsOne()
	
	fun getSpotByNumber(number: String): Spot? = spotQueries.selectSpotByNumber(number).executeAsOneOrNull()
	
	fun getSpotByCode(code: String): Spot? = spotQueries.selectSpotByCode(code).executeAsOneOrNull()

	fun countScannedSpots(entryId: String): Long = spotQueries.countScannedSpotsByEntry(entryId).executeAsOne()

	fun addSpots(spots: List<Spot>) {
		spotQueries.transaction {
			spots.forEach { spot ->
				spotQueries.insertSpot(
					number = spot.number,
					user = spot.user,
					entry = spot.entry,
					code = spot.code,
					scanned = spot.scanned,
					refusal = spot.refusal
				)
			}
		}
	}
	
	fun spotScanned(spotNumber: String) {
		val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
		spotQueries.spotScanned(now, spotNumber)
	}
	
	fun spotRefused(spotNumber: String) {
		val currentRefusal = spotQueries.selectSpotByNumber(spotNumber).executeAsOneOrNull()?.refusal ?: 0L
		spotQueries.spotRefused(currentRefusal + 1, spotNumber)
	}

	fun removeAllSpots() {
		spotQueries.removeAllSpots()
	}
}
