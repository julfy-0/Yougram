package app.yougram.feature.settings.player.store

/** Настройки магазина музыки. Адрес music.json на том же сайте, что и каталог плагинов (только HTTPS). */
object MusicStoreConfig {
    const val BASE_URL = "https://yougram-plugins.sdc9930222.workers.dev/"
    const val INDEX_URL = BASE_URL + "music.json"
}
