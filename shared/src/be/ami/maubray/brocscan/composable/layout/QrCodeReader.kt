package be.ami.maubray.brocscan.composable.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import qrscanner.CameraLens
import qrscanner.QrScanner

@Composable
fun QrCodeReader(
	onClose: () -> Unit,
	onCompletion: (String) -> Unit,
	onFailure: (String) -> Unit,
) {
	Dialog(
		onDismissRequest = onClose,
		properties = DialogProperties(usePlatformDefaultWidth = false),
	) {
		Box(modifier = Modifier.fillMaxSize()) {
			QrScanner(
				modifier = Modifier.fillMaxSize(),
				flashlightOn = false,
				cameraLens = CameraLens.Back,
				openImagePicker = false,
				onCompletion = onCompletion,
				imagePickerHandler = {},
				onFailure = onFailure,
			)
			IconButton(
				onClick = onClose,
				modifier = Modifier
					.align(Alignment.TopEnd)
					.padding(16.dp),
			) {
				Icon(
					imageVector = Icons.Default.Close,
					contentDescription = "Close QR Code reader",
					tint = Color.White,
				)
			}
		}
	}
}
