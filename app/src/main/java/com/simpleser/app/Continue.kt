package com.simpleser.app

/** What to play when an episode ends. */
enum class ContinueMode(val key: String, val label: String) {
    OFF("off", "Parar"),
    OLDER("older", "Siguiente más antiguo"),
    NEWER("newer", "Siguiente más reciente");

    companion object {
        fun fromKey(key: String?): ContinueMode = entries.firstOrNull { it.key == key } ?: OFF
    }
}

/**
 * The episodes to play, starting with [startId], then the rest of the same programme in
 * the [mode]'s direction. [episodes] is the list as shown (newest first). Finished ones
 * after the first are skipped, unless [startId] is finished itself: then the user is
 * listening again, and the rest follows as well, finished or not. With [ContinueMode.OFF]
 * just that episode; if [startId] isn't in the list, nothing.
 */
fun playQueue(
    episodes: List<Episode>,
    startId: String,
    mode: ContinueMode,
    isDone: (String) -> Boolean,
): List<Episode> {
    val index = episodes.indexOfFirst { it.id == startId }
    if (index < 0) return emptyList()
    val start = episodes[index]
    val next = when (mode) {
        ContinueMode.OFF -> emptyList()
        ContinueMode.OLDER -> episodes.drop(index + 1)
        ContinueMode.NEWER -> episodes.take(index).reversed()
    }
    if (isDone(start.id)) return listOf(start) + next
    return listOf(start) + next.filterNot { isDone(it.id) }
}
