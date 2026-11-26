package app.yougram.ota

private val VERSION_RE = Regex("""^v?(\d+)\.(\d+)\.(\d+)(?:-b(\d+)|-r)?$""")

/** [мажор, минор, патч, бета]. У релиза бета = Int.MAX_VALUE, поэтому 1.4.5 новее 1.4.5-b3. */
internal fun versionKey(name: String): List<Int>? {
    val g = VERSION_RE.matchEntire(name.trim())?.groupValues ?: return null
    return listOf(g[1].toInt(), g[2].toInt(), g[3].toInt(), if (g[4].isEmpty()) Int.MAX_VALUE else g[4].toInt())
}

internal val versionKeyOrder = Comparator<List<Int>> { a, b ->
    for (i in 0 until 4) {
        val d = a[i].compareTo(b[i])
        if (d != 0) return@Comparator d
    }
    0
}

/**
 * Новее ли обновление установленной сборки. Если версионный код известен (есть Update-*.json) — сравниваем коды,
 * иначе (обычный релиз с одним APK) — версии из тегов. Точную проверку versionCode всё равно делает [ApkVerifier] после скачивания.
 */
internal fun UpdateInfo.isNewerThan(config: OtaConfig): Boolean {
    if (versionCode > 0) return versionCode > config.versionCode
    val remote = versionKey(versionName) ?: return false
    val local = versionKey(config.versionName) ?: return false
    return versionKeyOrder.compare(remote, local) > 0
}
