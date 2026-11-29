package be.ami.maubray.brocscan.database

import be.ami.maubray.brocscan.Spot
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.core.annotation.Singleton
import kotlin.time.Clock

@Singleton
class SpotRepository(private val brocDatabase: BrocDatabase) {
	private val spotQueries = brocDatabase.database.spotQueries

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