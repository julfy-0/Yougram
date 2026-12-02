package app.yougram.feature.widget

import androidx.glance.appwidget.updateAll
import app.yougram.YougramApp
import app.yougram.feature.settings.player.MusicNotification
import app.yougram.feature.settings.player.MusicPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch

/**
 * Обновляет виджеты, когда меняются чаты или музыка. Вызывается один раз из [YougramApp.onCreate].
 * Если на рабочем столе нет ни одного виджета, updateAll почти ничего не стоит.
 */
object WidgetUpdater {
    private var started = false

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    fun start(app: YougramApp) {
        if (started) return
        started = true
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        // Чаты меняются часто (каждое сообщение): обновляем не чаще раза в 3 секунды.
        scope.launch {
            app.containerState.flatMapLatest { it.chatRepository.chats }.sample(3_000).collect {
                runCatching {
                    ChatsWidget().updateAll(app)
                    PinnedWidget().updateAll(app)
                    UnreadWidget().updateAll(app)
                }
            }
        }

        // Музыка: смена трека, пауза/play и приход обложки.
        scope.launch {
            combine(MusicPlayer.current, MusicPlayer.playing, MusicNotification.cover) { t, p, c -> Triple(t?.id, p, c) }
                .debounce(250)
                .collect { runCatching { MusicWidget().updateAll(app) } }
        }
    }
}
