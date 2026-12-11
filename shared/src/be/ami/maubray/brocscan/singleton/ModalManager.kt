package be.ami.maubray.brocscan.singleton

import androidx.compose.runtime.Composable
import be.ami.maubray.brocscan.DeviceVibrator
import be.ami.maubray.brocscan.Sound
import be.ami.maubray.brocscan.SoundPlayer
import be.ami.maubray.brocscan.composable.ModalButtonColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Singleton


data class ModalData(val title: String,
					 val body: ModalBody,
					 val confirmationButton: ModalButton,
					 val dismissButton: ModalButton? = null)

sealed interface ModalBody {
	data class Text(val text: String) : ModalBody
	class Content(val content: @Composable () -> Unit) : ModalBody
}


data class ModalButton(val label: String = "Ok",
					   val color: ModalButtonColor,
					   val action: () -> Unit = {})

@Singleton
class ModalManager(private val vibrator: DeviceVibrator,
				   private val soundPlayer: SoundPlayer) {
	
	private var data = MutableStateFlow<ModalData?>(null)
	private var isModalDisplayed = MutableStateFlow(false)
	
	val modalInformation = data.asStateFlow()
	val isDisplayed = isModalDisplayed.asStateFlow()
	
	fun showSuccess(title: String, message: String) {
		vibrator.vibrate()
		soundPlayer.play(Sound.RIGHT)
		showModal(
			ModalData(
				title = title,
				body = ModalBody.Text(message),
				confirmationButton = ModalButton(
					color = ModalButtonColor.SUCCESS
				)
			)
		)
	}
	
	fun showError(title: String, message: String) {
		vibrator.vibrateError()
		soundPlayer.play(Sound.WRONG)
		showModal(
			ModalData(
				title = title,
				body = ModalBody.Text(message),
				confirmationButton = ModalButton(
					color = ModalButtonColor.ERROR
				)
			)
		)
	}
	
	fun showModal(modalData: ModalData) {
		isModalDisplayed.value = true
		data.value = modalData
	}
	
	fun dismiss() {
		isModalDisplayed.value = false
		data.value = null
	}
}
