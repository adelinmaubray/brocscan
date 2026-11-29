package be.ami.maubray.brocscan.composable

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import be.ami.maubray.brocscan.DeviceVibrator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.annotation.Singleton

@Singleton
class Snackbar(private val vibrator: DeviceVibrator) {
	val hostState = SnackbarHostState()
	private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

	fun show(message: String, vibrate: Boolean = true) {
		scope.launch {
			hostState.currentSnackbarData?.dismiss()
			if (vibrate) vibrator.vibrate()
			hostState.showSnackbar(
				message = message,
				actionLabel = "Ok",
				duration = SnackbarDuration.Short
			)
		}
	}
}
