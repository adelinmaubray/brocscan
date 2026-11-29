package be.ami.maubray.brocscan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import be.ami.maubray.brocscan.composable.contextSnackbar
import be.ami.maubray.brocscan.composable.layout.*
import be.ami.maubray.brocscan.database.BrocRepository
import be.ami.maubray.brocscan.style.appColorScheme
import be.ami.maubray.brocscan.style.appTypography
import be.ami.maubray.brocscan.utils.HOUR_FORMAT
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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject
import kotlin.time.Clock


@Composable
fun App(contentPadding: Dp = 0.dp) {
	val repository = koinInject<BrocRepository>()
	
	// snackbar
	val snackbarHostState = remember { SnackbarHostState() }
	val showSnackbar = contextSnackbar(snackbarHostState)
	
	// entries radio button
	val entries by repository.observeAllEntries().collectAsState(initial = emptyList())
	var selectedEntryId by remember { mutableStateOf<String?>(null) }
	val selectedEntry = entries.firstOrNull { it.id == selectedEntryId } ?: entries.firstOrNull()
	
	// qr code reader
	var showQrCodeReader by remember { mutableStateOf(false) }
	
	// download file
	val scope = rememberCoroutineScope()
	val downloadLauncher = rememberFilePickerLauncher(
		type = FileKitType.File(extensions = listOf("txt")),
		onError = { failure -> showSnackbar("Download failed: ${failure.message}") }
	) { file ->
		if (file != null) scope.launch {
			try {
				
				// parse spots
				val spots = parseSpots(file.readString())
				
				// parse entries
				val existingById = repository.getAllEntries().associateBy { it.id }
				val newEntries = parseEntriesFromSpots(spots).map { entry ->
					val existingEntry = existingById[entry.id]
					if (existingEntry == null) entry else entry.copy(scanned = existingEntry.scanned)
				}
				
				// add or update entries
				val (toAdd, toUpdate) = newEntries.partition { existingById[it.id] == null }
				repository.addEntries(toAdd)
				toUpdate.forEach { repository.updateEntryTotal(it.id, it.total) }
				
				val spotsToSave = spots.filter { repository.getSpotByCode(it.code) == null }
				repository.addSpots(spotsToSave)
				showSnackbar("${spotsToSave.size} emplacements importés\n${newEntries.size} entrées mise à jour")
			} catch (e: Exception) {
				if (e is CancellationException) ensureActive()
				showSnackbar("Import failed: ${e.message}")
			}
		}
	}
	
	
	MaterialTheme(
		colorScheme = appColorScheme,
		typography = appTypography()
	) {
		Scaffold(
			topBar = { appTopBar() },
			snackbarHost = { SnackbarHost(snackbarHostState) }
		) { paddingValues ->
			BoxWithConstraints(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
				val iconSize = maxHeight * 0.35f
				
				Column(
					modifier = Modifier
						.background(MaterialTheme.colorScheme.background)
						.padding(contentPadding)
						.fillMaxSize()
				) {
					Column(
						modifier = Modifier
							.padding(5.dp)
							.windowInsetsPadding(WindowInsets.safeContent.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
							.fillMaxSize()
					) {
						EntryHeader(
							entries = entries,
							selected = selectedEntry,
							onSelected = {
								selectedEntryId = it.id
								showSnackbar("${it.id} selected!")
							}
						)
						
						Box(
							contentAlignment = Alignment.Center,
							modifier = Modifier
								.weight(1f)
								.fillMaxWidth()
						) {
							QrCodeScannerIcon(
								size = iconSize,
								onClick = { showQrCodeReader = true }
							)
							if (showQrCodeReader) {
								QrCodeReader(
									onClose = { showQrCodeReader = false },
									onCompletion = { code ->
										showQrCodeReader = false
										try {
											val spot = repository.getSpotByCode(code)
											
											if (spot == null) {
												showSnackbar("Donnée invalide: aucun emplacement n'a comme code [$code]")
												// Vibrate
												// Wrong sound
												// Modal
												return@QrCodeReader
											}
											
											// check the entry
											if (selectedEntry?.id != spot.entry) {
												showSnackbar("Emplacement n°${spot.number} - veuillez vous présentez à l'entrée ${spot.entry}")
												// Vibrate
												// Wrong sound
												// Modal
												return@QrCodeReader
											}
											
											// check the QR Code as already been scanned
											if (spot.scanned != null) {
												showSnackbar("Emplacement n°${spot.number} - QR Code déjà scanné à ${spot.scanned.format(HOUR_FORMAT)} - Déjà refusé : ${spot.refusal}")
												// Vibrate
												// Wrong sound
												// Modal
												repository.spotRefused(spot.number)
												return@QrCodeReader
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
									},
									onFailure = { message -> showSnackbar("QR Code reader failed: $message") }
								)
							}
						}
						
						Row(
							horizontalArrangement = Arrangement.SpaceBetween,
							verticalAlignment = Alignment.Bottom,
							modifier = Modifier.fillMaxWidth()
						) {
							ManualEntry(
								onSubmit = { code ->
									showSnackbar("Will do manual entrance [$code]")
								}
							)
							DataActions(
								onUpload = {
									scope.launch {
										try {
											val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
											val format = LocalDateTime.Format {
												year(); char('-'); monthNumber(); char('-'); day(); char('_'); hour(); char('-'); minute(); char('-'); second()
											}
											val spots = repository.getAllSpots()
											val fileName = "qr_code_export_" + now.format(format)
											val file = FileKit.openFileSaver(suggestedName = fileName, defaultExtension = "txt")
											if (file != null) {
												file.writeString(formatSpotsForExport(spots))
												showSnackbar("${spots.size} emplacements exportés")
											}
										} catch (e: Exception) {
											if (e is CancellationException) ensureActive()
											showSnackbar("Export failed: ${e.message}")
										}
									}
								},
								onDownload = { downloadLauncher.launch() },
								onWrongCode = { showSnackbar("Code incorrect") },
								onDelete = {
									val spotCount = repository.countSpots()
									val entryCount = repository.countEntries()
									repository.removeAllSpots()
									repository.removeAllEntries()
									showSnackbar("$spotCount emplacement et\n$entryCount entrées supprimés")
								}
							)
						}
					}
				}
			}
		}
	}
}
