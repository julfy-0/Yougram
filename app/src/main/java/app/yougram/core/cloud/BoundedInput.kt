package app.yougram.core.cloud

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

internal fun InputStream.readBounded(limit: Int): ByteArray {
    val result = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = read(buffer)
        if (count < 0) return result.toByteArray()
        if (count > limit - result.size()) throw IOException("Превышен размер данных Yougram Cloud")
        result.write(buffer, 0, count)
    }
}
