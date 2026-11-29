package be.ami.maubray.brocscan.database

import app.cash.sqldelight.adapter.primitive.IntColumnAdapter
import app.cash.sqldelight.db.SqlDriver
import be.ami.maubray.brocscan.AppDatabase
import be.ami.maubray.brocscan.Entry
import be.ami.maubray.brocscan.Spot
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

const val DATABASE_NAME = "brocscan.db"

@Singleton
class BrocRepository(@Provided driver: SqlDriver) {
	private val database = AppDatabase(
		driver = driver,
		entryAdapter = Entry.Adapter(
			totalAdapter = IntColumnAdapter,
			scannedAdapter = IntColumnAdapter
		)
	)
	private val entryQueries = database.entryQueries
	private val spotQueries = database.spotQueries

	fun getAllEntries(): List<Entry> = entryQueries.selectAllEntries().executeAsList()

	fun countEntries(): Long = entryQueries.countEntries().executeAsOne()

	fun getEntry(id: String): Entry? = entryQueries.selectEntryById(id).executeAsOneOrNull()

	fun addEntry(id: String, total: Int, scanned: Int) {
		entryQueries.insertEntry(id, total, scanned)
	}
	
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

	fun updateEntry(id: String, total: Int, scanned: Int) {
		entryQueries.updateEntry(total, scanned, id)
	}

	fun updateEntryTotal(id: String, total: Int) {
		entryQueries.updateEntryTotal(total, id)
	}

	fun deleteEntry(id: String) {
		entryQueries.deleteEntry(id)
	}

	fun removeAllEntries() {
		entryQueries.removeAllEntries()
	}

	fun getAllSpots(): List<Spot> = spotQueries.selectAllSpots().executeAsList()

	fun countSpots(): Long = spotQueries.countSpots().executeAsOne()

	fun getSpotsByEntry(entryId: String): List<Spot> = spotQueries.selectSpotsByEntry(entryId).executeAsList()

	fun getSpotByCode(code: String): Spot? = spotQueries.selectSpotByCode(code).executeAsOneOrNull()

	fun countScannedSpots(entryId: String): Long = spotQueries.countScannedSpotsByEntry(entryId).executeAsOne()

	fun addSpot(number: String, user: String, entryId: String, code: String, scanned: Boolean, refusal: Long?) {
		spotQueries.insertSpot(number, user, entryId, code, scanned, refusal)
	}

	fun addSpots(spots: List<Spot>) {
		spotQueries.transaction {
			spots.forEach { spot ->
				spotQueries.insertSpot(spot.number, spot.user, spot.entry, spot.code, spot.scanned, spot.refusal)
			}
		}
	}

	fun updateSpot(code: String, number: String, user: String, entryId: String, scanned: Boolean, refusal: Long?) {
		spotQueries.updateSpotByCode(number, user, entryId, scanned, refusal, code)
	}

	fun deleteSpot(code: String) {
		spotQueries.deleteSpotByCode(code)
	}

	fun removeAllSpots() {
		spotQueries.removeAllSpots()
	}
}
