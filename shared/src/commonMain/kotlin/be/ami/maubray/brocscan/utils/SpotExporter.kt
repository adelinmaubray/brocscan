package be.ami.maubray.brocscan.utils

import be.ami.maubray.brocscan.Spot
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format
import kotlinx.datetime.format.char

val HOUR_FORMAT = LocalDateTime.Format { hour(); char(':'); minute(); char(':'); second() }

fun formatSpotsForExport(spots: List<Spot>): String = buildString {
	appendLine("N°\tQRCode\tHeure\tRefus\tUser")
	spots.forEach { spot ->
		appendLine("${spot.number}\t${spot.code}\t${spot.scanned?.format(HOUR_FORMAT)}\t${spot.refusal}\t${spot.user}")
	}
}
