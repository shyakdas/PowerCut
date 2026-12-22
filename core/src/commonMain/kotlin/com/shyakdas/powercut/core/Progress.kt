package com.shyakdas.powercut.core

/** Everything we remember about the player. [best] is level number to rating (1 to 3). */
data class Progress(
    val best: Map<Int, Int> = emptyMap(),
    val muted: Boolean = false,
    val musicOff: Boolean = false,
    /** Vibration is off. */
    val still: Boolean = false,
    /** The story and the demo start by themselves only once. */
    val storySeen: Boolean = false,
    /** The last chapter whose guests were introduced. */
    val chapterSeen: Int = 1,
    val signedIn: Boolean = false,
    val loveSent: Boolean = false,
    /** False until the server has the love. We try again on the next launch. */
    val loveDelivered: Boolean = false,
) {
    val total: Int get() = best.values.sum()

    /** The first level not won yet. One more than the last level when all are won. */
    val next: Int get() = (1..Levels.count).firstOrNull { it !in best } ?: (Levels.count + 1)

    fun isOpen(level: Int): Boolean = level in best || level == next

    fun won(level: Int, rating: Int): Progress = withBest(mapOf(level to rating))

    /** Keeps the better rating of each level, so merging a phone and the cloud never loses anything. */
    fun withBest(other: Map<Int, Int>): Progress =
        copy(best = (best.keys + other.keys).associateWith { maxOf(best[it] ?: 0, other[it] ?: 0) })
}

/** Small key-value storage on the device: SharedPreferences on Android, NSUserDefaults on iOS. */
interface KeyValue {
    fun read(key: String): String?
    fun write(key: String, value: String)
}

class ProgressStore(private val disk: KeyValue) {

    fun load() = Progress(
        best = decode(disk.read(BEST).orEmpty()),
        muted = flag(MUTED),
        musicOff = flag(MUSIC_OFF),
        still = flag(STILL),
        storySeen = flag(STORY_SEEN),
        chapterSeen = disk.read(CHAPTER_SEEN)?.toIntOrNull() ?: 1,
        signedIn = flag(SIGNED_IN),
        loveSent = flag(LOVE_SENT),
        loveDelivered = flag(LOVE_DELIVERED),
    )

    fun save(progress: Progress) {
        disk.write(BEST, progress.best.entries.joinToString(",") { "${it.key}:${it.value}" })
        disk.write(MUTED, progress.muted.toString())
        disk.write(STILL, progress.still.toString())
        disk.write(MUSIC_OFF, progress.musicOff.toString())
        disk.write(STORY_SEEN, progress.storySeen.toString())
        disk.write(CHAPTER_SEEN, progress.chapterSeen.toString())
        disk.write(SIGNED_IN, progress.signedIn.toString())
        disk.write(LOVE_SENT, progress.loveSent.toString())
        disk.write(LOVE_DELIVERED, progress.loveDelivered.toString())
    }

    private fun flag(key: String) = disk.read(key) == "true"

    /** Damaged entries are skipped instead of crashing the game on launch. */
    private fun decode(text: String): Map<Int, Int> = text.split(",").mapNotNull { entry ->
        val level = entry.substringBefore(":").toIntOrNull() ?: return@mapNotNull null
        val rating = entry.substringAfter(":", "").toIntOrNull() ?: return@mapNotNull null
        (level to rating).takeIf { level in 1..Levels.count && rating in 1..3 }
    }.toMap()

    private companion object {
        const val BEST = "best"
        const val MUTED = "muted"
        const val STILL = "still"
        const val MUSIC_OFF = "music_off"
        const val STORY_SEEN = "story_seen"
        const val CHAPTER_SEEN = "chapter_seen"
        const val SIGNED_IN = "signed_in"
        const val LOVE_SENT = "love_sent"
        const val LOVE_DELIVERED = "love_delivered"
    }
}
