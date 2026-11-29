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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import be.ami.maubray.brocscan.composable.contextSnackbar
import be.ami.maubray.brocscan.composable.layout.*
import be.ami.maubray.brocscan.database.BrocRepository
import be.ami.maubray.brocscan.style.appColorScheme
import be.ami.maubray.brocscan.style.appTypography
import be.ami.maubray.brocscan.utils.parseEntriesFromSpots
import be.ami.maubray.brocscan.utils.parseSpots
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.readString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

@Composable
@Preview
fun App(contentPadding: Dp = 0.dp, repository: BrocRepository? = null) {
	
	// snackbar
	val snackbarHostState = remember { SnackbarHostState() }
	val showSnackbar = contextSnackbar(snackbarHostState)
	
	// entries radio button
	var entries by remember(repository) { mutableStateOf(repository?.getAllEntries() ?: emptyList()) }
	var selectedEntry by remember(entries) { mutableStateOf(entries.firstOrNull()) }
	
	// download file
	val scope = rememberCoroutineScope()
	val downloadLauncher = rememberFilePickerLauncher(
		type = FileKitType.File(extensions = listOf("txt")),
		onError = { failure -> showSnackbar("Download failed: ${failure.message}") }
	) { file ->
		if (file != null) scope.launch {
			try {
				val spots = parseSpots(file.readString())
				val newEntries = parseEntriesFromSpots(spots)
				repository?.let { repo ->
					newEntries.forEach { entry ->
						if (repo.getEntry(entry.id) == null) repo.addEntries(listOf(entry))
						else repo.updateEntryTotal(entry.id, entry.total)
					}
					val spotsToSave = spots.filter { repo.getSpotByCode(it.code) == null }
					repo.addSpots(spotsToSave)
					showSnackbar("${spotsToSave.size} emplacements importés\n${newEntries.size} entrées mise à jour")
				}
				entries = newEntries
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
								selectedEntry = it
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
								onClick = { showSnackbar("QR Code reader opened") }
							)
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
								onUpload = { showSnackbar("Will upload data") },
								onDownload = { downloadLauncher.launch() },
								onWrongCode = { showSnackbar("Code incorrect") },
								onDelete = {
									val spotCount = repository?.countSpots() ?: 0L
									val entryCount = repository?.countEntries() ?: 0L
									repository?.removeAllSpots()
									repository?.removeAllEntries()
									entries = emptyList()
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
