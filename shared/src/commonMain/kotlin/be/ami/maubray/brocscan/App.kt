package be.ami.maubray.brocscan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import be.ami.maubray.brocscan.composable.Snackbar
import be.ami.maubray.brocscan.composable.layout.*
import be.ami.maubray.brocscan.database.EntryRepository
import be.ami.maubray.brocscan.style.appColorScheme
import be.ami.maubray.brocscan.style.appTypography
import be.ami.maubray.brocscan.utils.SpotScanner
import org.koin.compose.koinInject


@Composable
fun App(contentPadding: Dp = 0.dp) {
	
	// injections
	val entryRepository = koinInject<EntryRepository>()
	val spotScanner = koinInject<SpotScanner>()
	val snackbar = koinInject<Snackbar>()
	
	// entries radio button
	val entries by entryRepository.observeAllEntries().collectAsState(initial = emptyList())
	var selectedEntryId by remember { mutableStateOf<String?>(null) }
	val selectedEntry = entries.firstOrNull { it.id == selectedEntryId } ?: entries.firstOrNull()
	
	// qr code reader
	var showQrCodeReader by remember { mutableStateOf(false) }
	
	
	MaterialTheme(
		colorScheme = appColorScheme,
		typography = appTypography()
	) {
		Scaffold(
			topBar = { appTopBar() },
			snackbarHost = { SnackbarHost(snackbar.hostState) }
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
								snackbar.show("${it.id} selected!")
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
										spotScanner.scanSpotByCode(code, selectedEntry?.id)
									},
									onFailure = { message -> snackbar.show("QR Code reader failed: $message") }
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
									spotScanner.scanManualEntry(code, selectedEntry?.id)
								}
							)
							DataActions()
						}
					}
				}
			}
		}
	}
}
