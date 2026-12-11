package be.ami.maubray.brocscan.singleton

import be.ami.maubray.brocscan.Entry
import be.ami.maubray.brocscan.database.EntryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import org.koin.core.annotation.Singleton

/** Centralized access to the list of entries and the currently selected entry.

- `val selectedEntry: StateFlow<Entry?> = ...` declares a public, read-only state holder. Consumers such as [`EntryHeader`](idea://symbol/EntryHeader) and [`SpotScanner`](idea://symbol/SpotScanner) can read `.value` or collect it, but cannot write to it.
- `combine(entries, selectedEntryId) { entries, id -> ... }` merges two flows:
- `entries` is the `StateFlow<List<Entry>>` fed from the database.
- [`selectedEntryId`](idea://symbol/selectedEntryId) is the private `MutableStateFlow<String?>` changed by `select(id)`. Whenever either one emits a new value, the lambda runs again with the latest value of both.
- `entries.firstOrNull { it.id == id }` picks the entry whose id matches the user's selection.
- `?: entries.firstOrNull()` is the fallback. It applies when nothing is selected yet (`id` is `null`), or when the selected id no longer exists (for example after [`removeAllEntries()`](idea://symbol/removeAllEntries%28%29)). The result is the first entry, or `null` if the list is empty. This mirrors the old [`selectedEntry`](idea://symbol/selectedEntry) logic that was in [`App`](idea://symbol/App), so the first entry is selected by default.
- [`.stateIn(scope, SharingStarted.Eagerly, null)`](idea://symbol/.stateIn%28scope%2C+SharingStarted.Eagerly%2C+null%29) converts the cold [`Flow`](idea://symbol/Flow) produced by `combine` into a [`StateFlow`](idea://symbol/StateFlow):
- `scope` is the service's private [`CoroutineScope`](idea://symbol/CoroutineScope), where the collection runs.
- [`SharingStarted.Eagerly`](idea://symbol/SharingStarted.Eagerly) starts collecting immediately, even with no subscribers. This matters because [`SpotScanner`](idea://symbol/SpotScanner) reads [`selectedEntry.value`](idea://symbol/selectedEntry.value) directly, with no collector, so the value must always be current.
- `null` is the initial value, used until the first combined emission. Because `entries` already starts with [`emptyList()`](idea://symbol/emptyList%28%29), the first emission arrives almost immediately, but it is asynchronous on [`Dispatchers.Default`](idea://symbol/Dispatchers.Default).
 */
@Singleton
class EntryService(entryRepository: EntryRepository) {
	private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
	private val selectedEntryId = MutableStateFlow<String?>(null)
	
	val entries: StateFlow<List<Entry>> = entryRepository.observeAllEntries()
		.stateIn(scope, SharingStarted.Eagerly, emptyList())
	
	val selectedEntry: StateFlow<Entry?> = combine(entries, selectedEntryId) { entries, id ->
		entries.firstOrNull { it.id == id } ?: entries.firstOrNull()
	}.stateIn(scope, SharingStarted.Eagerly, null)
	
	fun select(id: String) {
		selectedEntryId.value = id
	}
}
