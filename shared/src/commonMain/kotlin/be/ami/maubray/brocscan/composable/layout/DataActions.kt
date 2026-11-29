package be.ami.maubray.brocscan.composable.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.CloudDownload
import androidx.compose.material.icons.twotone.CloudUpload
import androidx.compose.material.icons.twotone.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import be.ami.maubray.brocscan.Sound
import be.ami.maubray.brocscan.SoundPlayer
import be.ami.maubray.brocscan.composable.Snackbar
import be.ami.maubray.brocscan.database.EntryRepository
import be.ami.maubray.brocscan.database.SpotRepository
import be.ami.maubray.brocscan.singleton.FileManagement
import be.ami.maubray.brocscan.style.GREEN
import be.ami.maubray.brocscan.style.RED
import org.koin.compose.koinInject

private const val DELETE_SECRET_CODE = "4738"

@Composable
fun DataActions() {
	
	// injection
	val spotRepository = koinInject<SpotRepository>()
	val entryRepository = koinInject<EntryRepository>()
	val snackbar = koinInject<Snackbar>()
	val fileManagement = koinInject<FileManagement>()
	val soundPlayer = koinInject<SoundPlayer>()
	
	// download file
	val scope = rememberCoroutineScope()
	val downloadLauncher = fileManagement.downloadLauncher(scope)
	
	var showDeleteDialog by remember { mutableStateOf(false) }

	Column(
		horizontalAlignment = Alignment.End,
		verticalArrangement = Arrangement.spacedBy(10.dp)
	) {
		Icon(
			imageVector = Icons.TwoTone.CloudDownload,
			contentDescription = "Importer les données depuis l'appareil ou le cloud",
			tint = MaterialTheme.colorScheme.primary,
			modifier = Modifier
				.requiredSize(50.dp)
				.clickable { downloadLauncher.launch() },
		)
		Icon(
			imageVector = Icons.TwoTone.CloudUpload,
			contentDescription = "Exporter les données vers l'appareil",
			tint = MaterialTheme.colorScheme.secondary,
			modifier = Modifier
				.requiredSize(50.dp)
				.clickable { fileManagement.onUpload(scope) },
		)
		Icon(
			imageVector = Icons.TwoTone.Delete,
			contentDescription = "Supprimer les données",
			tint = MaterialTheme.colorScheme.error,
			modifier = Modifier
				.requiredSize(50.dp)
				.clickable { showDeleteDialog = true },
		)
	}
	
	if (showDeleteDialog) {
		var secretCode by remember { mutableStateOf("") }
		val onConfirm = {
			showDeleteDialog = false
			if (secretCode == DELETE_SECRET_CODE) {
				val spotCount = spotRepository.countSpots()
				val entryCount = entryRepository.countEntries()
				spotRepository.removeAllSpots()
				entryRepository.removeAllEntries()
				snackbar.show("$spotCount emplacement et\n$entryCount entrées supprimés")
			} else {
				snackbar.show("Code incorrect")
				soundPlayer.play(Sound.WRONG)
			}
		}
		AlertDialog(
			onDismissRequest = { showDeleteDialog = false },
			title = { Text("Entrez le code secret") },
			text = {
				OutlinedTextField(
					value = secretCode,
					onValueChange = { secretCode = it.filter(Char::isDigit) },
					singleLine = true,
					visualTransformation = PasswordVisualTransformation(),
					keyboardOptions = KeyboardOptions(
						keyboardType = KeyboardType.NumberPassword,
						imeAction = ImeAction.Done,
					),
					keyboardActions = KeyboardActions(onDone = { onConfirm() }),
				)
			},
			confirmButton = {
				TextButton(
					onClick = { onConfirm() },
					colors = ButtonDefaults.textButtonColors(contentColor = GREEN),
				) { Text("OK") }
			},
			dismissButton = {
				TextButton(
					onClick = { showDeleteDialog = false },
					colors = ButtonDefaults.textButtonColors(contentColor = RED),
				) { Text("Cancel") }
			},
		)
	}
}
