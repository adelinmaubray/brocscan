package be.ami.maubray.brocscan.utils

import be.ami.maubray.brocscan.database.BrocRepository
import kotlinx.datetime.format
import org.koin.core.annotation.Singleton

@Singleton
class SpotScanner(private val repository: BrocRepository) {

	fun scanSpotByCode(
		code: String,
		selectedEntryId: String?,
		showSnackbar: (String) -> Unit,
	) {
		try {
			val spot = repository.getSpotByCode(code)

			if (spot == null) {
				showSnackbar("Donnée invalide: aucun emplacement n'a comme code [$code]")
				// Vibrate
				// Wrong sound
				// Modal
				return
			}

			// check the entry
			if (selectedEntryId != spot.entry) {
				showSnackbar("Emplacement n°${spot.number} - veuillez vous présentez à l'entrée ${spot.entry}")
				// Vibrate
				// Wrong sound
				// Modal
				return
			}

			// check the QR Code as already been scanned
			if (spot.scanned != null) {
				showSnackbar("Emplacement n°${spot.number} - QR Code déjà scanné à ${spot.scanned.format(HOUR_FORMAT)} - Déjà refusé : ${spot.refusal}")
				// Vibrate
				// Wrong sound
				// Modal
				repository.spotRefused(spot.number)
				return
			}


			// if all OK update the spot and the entry
			repository.spotScanned(spot.number)

			val entry = repository.getEntry(spot.entry) ?: throw IllegalStateException("Entry does not exist")
			repository.updateScannedTotal(entry.id)

			showSnackbar("Bonne Journée - Emplacement n°${spot.number}")
			// Vibrate
			// OK sound
			// Modal
		} catch (e: Exception) {
			showSnackbar("Error updating entry: ${e.message}")
		}
	}

	fun scanManualEntry(
		input: String,
		selectedEntryId: String?,
		showSnackbar: (String) -> Unit,
	) {
		try {
			val spotNumber = input.dropLast(2)
			val verificationCode = input.takeLast(2)
			val spot = repository.getSpotByNumber(spotNumber)

			if (spot == null || spot.code.takeLast(2) != verificationCode) {
				showSnackbar("Donnée invalide: [$input] ne correspond à aucun emplacement")
				// Vibrate
				// Wrong sound
				// Modal
				return
			}

			scanSpotByCode(spot.code, selectedEntryId, showSnackbar)
		} catch (e: Exception) {
			showSnackbar("Error updating entry: ${e.message}")
		}
	}
}
