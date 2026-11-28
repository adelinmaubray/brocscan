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
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name

@Composable
@Preview
fun App(contentPadding: Dp = 0.dp, repository: BrocRepository? = null) {
	
	// snackbar
	val snackbarHostState = remember { SnackbarHostState() }
	val showSnackbar = contextSnackbar(snackbarHostState)
	
	// download file
	val downloadLauncher = rememberFilePickerLauncher(
		type = FileKitType.File(extensions = listOf("txt")),
		onError = { failure -> showSnackbar("Download failed: ${failure.message}") }
	) { file ->
		if (file != null) showSnackbar("${file.name} selected")
	}
	
	// entries radio button
	val entries = remember(repository) { repository?.getAllEntries() ?: emptyList() }
	var selectedEntry by remember(entries) { mutableStateOf(entries.firstOrNull()) }
	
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
								onDelete = { showSnackbar("Will delete data") }
							)
						}
					}
				}
			}
		}
	}
}
