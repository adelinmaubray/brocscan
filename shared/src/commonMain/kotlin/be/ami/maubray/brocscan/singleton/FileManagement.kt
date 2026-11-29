package be.ami.maubray.brocscan.singleton

import androidx.compose.runtime.Composable
import be.ami.maubray.brocscan.composable.Snackbar
import be.ami.maubray.brocscan.database.EntryRepository
import be.ami.maubray.brocscan.database.SpotRepository
import be.ami.maubray.brocscan.utils.formatSpotsForExport
import be.ami.maubray.brocscan.utils.parseEntriesFromSpots
import be.ami.maubray.brocscan.utils.parseSpots
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.readString
import io.github.vinceglb.filekit.writeString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import org.koin.core.annotation.Singleton
import kotlin.time.Clock

@Singleton
class FileManagement(
	private val entryRepository: EntryRepository,
	private val spotRepository: SpotRepository,
	private val snackbar: Snackbar,
) {

	@Composable
	fun downloadLauncher(scope: CoroutineScope) = rememberFilePickerLauncher(
		type = FileKitType.File(extensions = listOf("txt")),
		onError = { failure -> snackbar.show("Download failed: ${failure.message}") }
	) { file ->
		if (file != null) scope.launch {
			try {

				// parse spots
				val spots = parseSpots(file.readString())

				// parse entries
				val existingById = entryRepository.getAllEntries().associateBy { it.id }
				val newEntries = parseEntriesFromSpots(spots).map { entry ->
					val existingEntry = existingById[entry.id]
					if (existingEntry == null) entry else entry.copy(scanned = existingEntry.scanned)
				}

				// add or update entries
				val (toAdd, toUpdate) = newEntries.partition { existingById[it.id] == null }
				entryRepository.addEntries(toAdd)
				toUpdate.forEach { entryRepository.updateEntryTotal(it.id, it.total) }

				val spotsToSave = spots.filter { spotRepository.getSpotByCode(it.code) == null }
				spotRepository.addSpots(spotsToSave)
				snackbar.show("${spotsToSave.size} emplacements importés\n${newEntries.size} entrées mise à jour")
			} catch (e: Exception) {
				if (e is CancellationException) ensureActive()
				snackbar.show("Import failed: ${e.message}")
			}
		}
	}

	fun onUpload(scope: CoroutineScope) {
		scope.launch {
			try {
				val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
				val format = LocalDateTime.Format {
					year(); char('-'); monthNumber(); char('-'); day(); char('_'); hour(); char('-'); minute(); char('-'); second()
				}
				val spots = spotRepository.getAllSpots()
				val fileName = "qr_code_export_" + now.format(format)
				val file = FileKit.openFileSaver(suggestedName = fileName, defaultExtension = "txt")
				if (file != null) {
					file.writeString(formatSpotsForExport(spots))
					snackbar.show("${spots.size} emplacements exportés")
				}
			} catch (e: Exception) {
				if (e is CancellationException) ensureActive()
				snackbar.show("Export failed: ${e.message}")
			}
		}
	}
}
