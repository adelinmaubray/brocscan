package be.ami.maubray.brocscan.utils

import be.ami.maubray.brocscan.Spot

fun parseSpots(content: String): List<Spot> =
	content.lines().mapIndexedNotNull { index, line ->
		if (line.isBlank()) return@mapIndexedNotNull null

		val fields = line.split("\t")
		require(fields.size == 4) {
			"Line ${index + 1} must have 4 tab-separated fields (number, code, entry, user), found ${fields.size}"
		}

		Spot(
			number = fields[0].trim(),
			user = fields[3].trim(),
			entry = fields[2].trim(),
			code = fields[1].trim(),
			scanned = false,
			refusal = null,
		)
	}
