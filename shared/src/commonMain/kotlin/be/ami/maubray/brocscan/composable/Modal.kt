package be.ami.maubray.brocscan.composable

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import be.ami.maubray.brocscan.singleton.ModalBody
import be.ami.maubray.brocscan.singleton.ModalManager
import be.ami.maubray.brocscan.style.GREEN
import be.ami.maubray.brocscan.style.RED
import org.koin.compose.koinInject

enum class ModalButtonColor(val color: Color) {
	SUCCESS(GREEN),
	ERROR(RED)
}

@Composable
fun Modal() {
	
	val modalManager = koinInject<ModalManager>()
	val data by modalManager.modalInformation.collectAsState()
	val displayModal by modalManager.isDisplayed.collectAsState()
	
	if (displayModal) {
		AlertDialog(
			onDismissRequest = { modalManager.dismiss() },
			title = { data?.title?.let { Text(it, fontSize = 24.sp, fontWeight = FontWeight.Bold) } },
			text = {
				when (val body = data?.body) {
					is ModalBody.Text -> Text(body.text, fontSize = 20.sp)
					is ModalBody.Content -> body.content()
					null -> Unit
				}
			},
			confirmButton = {
				TextButton(
					colors = ButtonDefaults.textButtonColors(
						contentColor = data?.confirmationButton?.color?.color ?: Color.Unspecified
					),
					onClick = {
						data?.confirmationButton?.action?.invoke()
						modalManager.dismiss()
					},
				) { data?.confirmationButton?.let { Text(it.label, fontSize = 18.sp) }  }
			},
			dismissButton = {
				if (data?.dismissButton != null) {
					TextButton(
						colors = ButtonDefaults.textButtonColors(
							contentColor = data?.dismissButton?.color?.color ?: Color.Unspecified
						),
						onClick = {
							data?.dismissButton?.action?.invoke()
							modalManager.dismiss()
						},
					) { data?.dismissButton?.let { Text(it.label, fontSize = 18.sp) } }
				}
			},
		)
	}
	
}
