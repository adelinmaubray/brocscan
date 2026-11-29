package be.ami.maubray.brocscan.composable.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import be.ami.maubray.brocscan.composable.Snackbar
import be.ami.maubray.brocscan.singleton.SpotScanner
import org.koin.compose.koinInject

@Composable
fun QrCodeScannerIcon(size: Dp) {
	
	// injection
	val spotScanner = koinInject<SpotScanner>()
	val snackbar = koinInject<Snackbar>()
	
	var showQrCodeReader by remember { mutableStateOf(false) }
	
	Icon(
		imageVector = Icons.TwoTone.QrCodeScanner,
		contentDescription = "Open QR Code reader",
		tint = MaterialTheme.colorScheme.primary,
		modifier = Modifier
			.requiredSize(size)
			.clickable { showQrCodeReader = true },
	)
	
	if (showQrCodeReader) {
		QrCodeReader(
			onClose = { showQrCodeReader = false },
			onCompletion = { code ->
				showQrCodeReader = false
				spotScanner.scanSpotByCode(code)
			},
			onFailure = { message -> snackbar.show("QR Code reader failed: $message") } ,
		)
	}
}
