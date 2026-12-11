package be.ami.maubray.brocscan.singleton

import be.ami.maubray.brocscan.database.EntryRepository
import be.ami.maubray.brocscan.database.SpotRepository
import be.ami.maubray.brocscan.utils.HOUR_FORMAT
import kotlinx.datetime.format
import org.koin.core.annotation.Singleton

@Singleton
class SpotScanner(private val entryRepository: EntryRepository,
				  private val entryService: EntryService,
				  private val spotRepository: SpotRepository,
				  private val snackbar: Snackbar,
				  private val modalManager: ModalManager) {
	
	fun scanSpotByCode(code: String) {
		try {
			val spot = spotRepository.getSpotByCode(code)
			
			if (spot == null) {
				modalManager.showError("Donnée invalide", "aucun emplacement n'a comme code [$code]")
				return
			}
			
			// check the entry
			if (entryService.selectedEntry.value?.id != spot.entry) {
				modalManager.showError("Mauvaise entrée !", "Emplacement n°${spot.number}\n\nVeuillez vous présentez à l'entrée ${spot.entry}")
				return
			}
			
			// check the QR Code as already been scanned
			if (spot.scanned != null) {
				modalManager.showError(
					"QR Code déjà scanné",
					"Emplacement n°${spot.number}\n\nQR Code déjà scanné à ${spot.scanned.format(HOUR_FORMAT)}\n\nDéjà refusé : ${spot.refusal}"
				)
				spotRepository.spotRefused(spot.number)
				return
			}
			
			// if all OK update the spot and the entry
			spotRepository.spotScanned(spot.number)
			val entry = entryRepository.getEntry(spot.entry) ?: throw IllegalStateException("Entry does not exist")
			entryRepository.updateScannedTotal(entry.id)
			modalManager.showSuccess("Bonne Journée", "Emplacement n°${spot.number}")
			
		} catch (e: Exception) {
			snackbar.show("Error updating entry: ${e.message}")
		}
	}
	
	fun scanManualEntry(input: String) {
		try {
			val spotNumber = input.dropLast(2)
			val verificationCode = input.takeLast(2)
			val spot = spotRepository.getSpotByNumber(spotNumber)
			
			if (spot == null || spot.code.takeLast(2) != verificationCode) {
				modalManager.showError("Donnée invalide", "[$input] ne correspond à aucun emplacement")
				return
			}
			
			scanSpotByCode(spot.code)
		} catch (e: Exception) {
			snackbar.show("Error updating entry: ${e.message}")
		}
	}
}
