package be.ami.maubray.brocscan.database

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import be.ami.maubray.brocscan.Entry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Singleton

@Singleton
class EntryRepository(private val brocDatabase: BrocDatabase) {
	private val entryQueries = brocDatabase.database.entryQueries

	fun getAllEntries(): List<Entry> = entryQueries.selectAllEntries().executeAsList()

	fun observeAllEntries(): Flow<List<Entry>> = entryQueries.selectAllEntries().asFlow().mapToList(Dispatchers.Default)

	fun countEntries(): Long = entryQueries.countEntries().executeAsOne()

	fun getEntry(id: String): Entry? = entryQueries.selectEntryById(id).executeAsOneOrNull()

	fun addEntries(entries: List<Entry>) {
		entryQueries.transaction {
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
}