package app.yougram.feature.chat.data

import java.io.File

/** Only a completed upload can mark an app-created staging copy for expiration. */
internal class OutgoingCache(private val cache: File) {
    private val outgoing = File(cache, "outgoing")
    private val sent = File(cache, "sent-copies")
    private val recording = Regex("""(?:voice_[0-9]+[.]ogg|round_[0-9]+(?:_m)?[.]mp4)""")

    fun markUploaded(path: String) {
        val file = File(path)
        val kind = when {
            file.parentFile == outgoing -> "out"
            file.parentFile == cache && recording.matches(file.name) -> "recording"
            else -> return
        }
        val dir = File(sent, kind)
        dir.mkdirs()
        File(dir, file.name).createNewFile()
    }

    fun expire(now: Long, budget: Long = 256L shl 20) {
        val copies = mutableListOf<Pair<File, File>>()
        var bytes = 0L
        for ((kind, dir) in listOf("out" to outgoing, "recording" to cache)) {
            File(sent, kind).listFiles().orEmpty().forEach { marker ->
                if (!marker.isFile || (kind == "recording" && !recording.matches(marker.name))) return@forEach
                val file = File(dir, marker.name)
                // Never use an old completion marker for a new upload reusing the path.
                if (!file.isFile || file.lastModified() > marker.lastModified()) {
                    marker.delete()
                    return@forEach
                }
                bytes += file.length()
                copies.add(marker to file)
            }
        }
        for ((marker, file) in copies.sortedBy { it.first.lastModified() }) {
            val age = now - marker.lastModified()
            if (age < 10 * 60_000L || (age < 24 * 60 * 60_000L && bytes <= budget)) break
            val size = file.length()
            if (file.lastModified() <= marker.lastModified() && file.delete()) {
                bytes -= size
                marker.delete()
            }
        }
    }
}
