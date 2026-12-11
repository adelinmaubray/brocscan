package be.ami.maubray.brocscan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import be.ami.maubray.brocscan.composable.Modal
import be.ami.maubray.brocscan.composable.layout.*
import be.ami.maubray.brocscan.singleton.Snackbar
import be.ami.maubray.brocscan.style.appColorScheme
import be.ami.maubray.brocscan.style.appTypography
import org.koin.compose.koinInject


@Composable
fun App(contentPadding: Dp = 0.dp) {
	
	val snackbar = koinInject<Snackbar>()
	
	MaterialTheme(
		colorScheme = appColorScheme,
		typography = appTypography()
	) {
		Modal()
		Scaffold(
			topBar = { appTopBar() },
			snackbarHost = { SnackbarHost(snackbar.hostState) }
		) { paddingValues ->
			BoxWithConstraints(
				modifier = Modifier
					.padding(paddingValues)
					.consumeWindowInsets(paddingValues)
					.fillMaxSize()
			) {
				val qrCodeIconSize = maxHeight * 0.35f
				Column(
					modifier = Modifier
						.background(MaterialTheme.colorScheme.background)
						.padding(contentPadding + 16.dp)
						.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
						.fillMaxSize()
				) {
					EntryHeader()
					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.weight(1f)
							.fillMaxWidth()
					) { QrCodeScannerIcon(size = qrCodeIconSize) }
					Row(
						horizontalArrangement = Arrangement.SpaceBetween,
						verticalAlignment = Alignment.Bottom,
						modifier = Modifier.fillMaxWidth()
					) {
						ManualEntry()
						DataActions()
					}
				}
			}
		}
	}
}
