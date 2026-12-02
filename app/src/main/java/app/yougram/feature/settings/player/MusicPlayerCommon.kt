package app.yougram.feature.settings.player

import androidx.compose.runtime.Composable
import app.yougram.core.i18n.tr

/** Подпись скорости воспроизведения: «1x», «1.25x». Общая для мини-плеера и полного экрана. */
internal fun speedLabel(v: Float): String =
    (if (v % 1f == 0f) v.toInt().toString() else v.toString().trimEnd('0')) + "x"

/** Исполнитель для показа: если тег пуст — «Неизвестный исполнитель». */
@Composable
internal fun MusicTrack.artistLabel(): String = artist.ifBlank { tr("Неизвестный исполнитель") }
