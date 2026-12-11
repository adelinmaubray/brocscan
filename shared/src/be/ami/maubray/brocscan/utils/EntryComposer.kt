package be.ami.maubray.brocscan.utils

import be.ami.maubray.brocscan.Entry
import be.ami.maubray.brocscan.Spot

fun parseEntriesFromSpots(spots: List<Spot>) =
	spots.groupBy { it.entry }
		.map {
			Entry(
				id = it.key,
				total = it.value.size,
				scanned = 0
			)
		}
		.sortedBy { it.id }
