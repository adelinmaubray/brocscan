package be.ami.maubray.brocscan.composable.layout

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import be.ami.maubray.brocscan.Sound
import be.ami.maubray.brocscan.SoundPlayer
import be.ami.maubray.brocscan.composable.RadioGroup
import be.ami.maubray.brocscan.composable.Snackbar
import be.ami.maubray.brocscan.singleton.EntryService
import org.koin.compose.koinInject

@Composable
fun EntryHeader() {
	
	// injections
	val entryService = koinInject<EntryService>()
	val snackbar = koinInject<Snackbar>()
	val soundPlayer = koinInject<SoundPlayer>()
	
	val entries by entryService.entries.collectAsState()
	val selected by entryService.selectedEntry.collectAsState()
	
	val prefix = "Entrée "
	
	if (entries.isEmpty()) {
		Text(
			"Aucune donnée importée !",
			fontSize = 24.sp,
			textAlign = TextAlign.Center,
			modifier = Modifier.fillMaxWidth()
		)
	} else {
		RadioGroup(
			modifier = Modifier.fillMaxWidth(),
			options = entries,
			selected = selected,
			onSelected = {
				if (it != selected) {
					soundPlayer.play(Sound.RIGHT)
					entryService.select(it.id)
					snackbar.show("$prefix${it.id} sélectionnée")
				}
			},
			label = { entry -> entry.id },
			labelPrefix = prefix,
			trailing = { entry ->
				Text(
					"${entry.scanned}/${entry.total}",
					color = MaterialTheme.colorScheme.secondary,
					fontWeight = FontWeight.SemiBold,
					fontSize = 20.sp
				)
			}
		)
	}
}
