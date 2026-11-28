package be.ami.maubray.brocscan.database

import app.cash.sqldelight.db.SqlDriver
import be.ami.maubray.brocscan.space_tutorial.cache.AppDatabase
import be.ami.maubray.brocscan.space_tutorial.cache.Entry
import be.ami.maubray.brocscan.space_tutorial.cache.Spot

const val DATABASE_NAME = "brocscan.db"

class BrocRepository(driver: SqlDriver) {
	private val database = AppDatabase(driver)
	private val entryQueries = database.entryQueries
	private val spotQueries = database.spotQueries

	fun getAllEntries(): List<Entry> = entryQueries.selectAllEntries().executeAsList()

	fun getEntry(id: String): Entry? = entryQueries.selectEntryById(id).executeAsOneOrNull()

	fun addEntry(id: String, description: String, total: Long, scanned: Long) {
		entryQueries.insertEntry(id, description, total, scanned)
	}

	fun updateEntry(id: String, description: String, total: Long, scanned: Long) {
		entryQueries.updateEntry(description, total, scanned, id)
	}

	fun deleteEntry(id: String) {
		entryQueries.deleteEntry(id)
	}

	fun removeAllEntries() {
		entryQueries.removeAllEntries()
	}

	fun getAllSpots(): List<Spot> = spotQueries.selectAllSpots().executeAsList()

	fun getSpotsByEntry(entryId: String): List<Spot> = spotQueries.selectSpotsByEntry(entryId).executeAsList()

	fun getSpotByCode(code: String): Spot? = spotQueries.selectSpotByCode(code).executeAsOneOrNull()

	fun countScannedSpots(entryId: String): Long = spotQueries.countScannedSpotsByEntry(entryId).executeAsOne()

	fun addSpot(number: Long, user: String, entryId: String, code: String, scanned: Boolean, refusal: Long?) {
		spotQueries.insertSpot(number, user, entryId, code, scanned, refusal)
	}

	fun updateSpot(code: String, number: Long, user: String, entryId: String, scanned: Boolean, refusal: Long?) {
		spotQueries.updateSpotByCode(number, user, entryId, scanned, refusal, code)
	}

	fun deleteSpot(code: String) {
		spotQueries.deleteSpotByCode(code)
	}

	fun removeAllSpots() {
		spotQueries.removeAllSpots()
	}
}
