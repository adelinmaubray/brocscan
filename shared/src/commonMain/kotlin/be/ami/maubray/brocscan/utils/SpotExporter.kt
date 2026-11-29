package be.ami.maubray.brocscan.utils

import be.ami.maubray.brocscan.Spot

fun formatSpotsForExport(spots: List<Spot>): String = buildString {
	appendLine("N°\tQRCode\tHeure\tRefus\tUser")
	spots.forEach { spot ->
		appendLine("${spot.number}\t${spot.code}\t${spot.scanned}\t${spot.refusal}\t${spot.user}")
	}
}
