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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import be.ami.maubray.brocscan.Sound
import be.ami.maubray.brocscan.SoundPlayer
import be.ami.maubray.brocscan.composable.ModalButtonColor
import be.ami.maubray.brocscan.database.EntryRepository
import be.ami.maubray.brocscan.database.SpotRepository
import be.ami.maubray.brocscan.singleton.*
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
	val modalManager = koinInject<ModalManager>()
	
	// download file
	val scope = rememberCoroutineScope()
	val downloadLauncher = fileManagement.downloadLauncher(scope)
	
	// modal
	var secretCode by remember { mutableStateOf("") }
	val onConfirm = remember {
		{
			if (secretCode == DELETE_SECRET_CODE) {
				val spotCount = spotRepository.countSpots()
				val entryCount = entryRepository.countEntries()
				spotRepository.removeAllSpots()
				entryRepository.removeAllEntries()
				snackbar.show("$entryCount entrées et\n$spotCount emplacements supprimés")
			} else {
				snackbar.show("Code incorrect")
				soundPlayer.play(Sound.WRONG)
			}
			secretCode = ""
		}
	}
	
	val deleteDataModal = remember {
		ModalData(
			title = "Entrez le code secret",
			body = ModalBody.Content(
				content = {
					OutlinedTextField(
						value = secretCode,
						onValueChange = { secretCode = it.filter(Char::isDigit) },
						singleLine = true,
						visualTransformation = PasswordVisualTransformation(),
						keyboardOptions = KeyboardOptions(
							keyboardType = KeyboardType.NumberPassword,
							imeAction = ImeAction.Done,
						),
						keyboardActions = KeyboardActions(onDone = {
							onConfirm()
							modalManager.dismiss()
						}),
					)
				}
			),
			confirmationButton = ModalButton(
				label = "Ok", color = ModalButtonColor.ERROR, action = onConfirm
			),
			dismissButton = ModalButton(
				label = "Annuler", color = ModalButtonColor.SUCCESS
			)
		)
	}
	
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
				.clickable { modalManager.showModal(deleteDataModal) },
		)
	}
}
