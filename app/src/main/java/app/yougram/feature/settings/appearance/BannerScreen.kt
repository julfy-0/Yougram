package app.yougram.feature.settings.appearance

import app.yougram.core.ui.theme.selectionChipColors
import app.yougram.core.i18n.tr
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import app.yougram.core.cloud.LocalPhotoBannerRepository
import app.yougram.core.cloud.LocalPhotoBanners
import app.yougram.core.ui.component.PhotoBannerImage
import kotlinx.coroutines.launch
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import app.yougram.core.ui.component.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.glass.plateColor
import app.yougram.core.ui.component.OutlinedButton
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.ui.component.BannerPalettes
import app.yougram.core.ui.component.BannerPatternNames
import app.yougram.core.ui.component.BannerShapeNames
import app.yougram.core.ui.component.CustomBannerImage
import app.yougram.core.ui.component.ProfileBanner
import app.yougram.core.ui.component.deleteCustomBanner
import app.yougram.feature.badge.data.YougramBanner
import app.yougram.feature.chat.data.BadgeSync
import kotlinx.coroutines.sync.withLock
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SwitchRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VerifiedUser
import app.yougram.feature.settings.component.SettingsPageColumn

private data class BannerPreset(val name: String, val banner: YougramBanner)

private val Presets = listOf(
    BannerPreset("Закат", YougramBanner(palette = 1, pattern = 4, shape = 0)),
    BannerPreset("Неон", YougramBanner(palette = 4, pattern = 1, shape = 3)),
    BannerPreset("Изумруд", YougramBanner(palette = 2, pattern = 3, shape = 0)),
    BannerPreset("Космос", YougramBanner(palette = 14, pattern = 1, shape = 3)),
    BannerPreset("Огонь", YougramBanner(palette = 11, pattern = 2, shape = 1)),
    BannerPreset("Золото", YougramBanner(palette = 3, pattern = 5, shape = 0)),
    BannerPreset("Киберпанк", YougramBanner(palette = 8, pattern = 1, shape = 2)),
    BannerPreset("Минимализм", YougramBanner(palette = 9, pattern = 0, shape = 0)),
)

/** Подложка секции: та же плашка, что у групп настроек, с крупным скруглением. */
@Composable
private fun Plate(content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = plateColor(PlateArea.Settings),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }
}

/** Редактор баннера профиля. Баннер увидят только пользователи Yougram. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BannerScreen(settings: SettingsRepository, contentPadding: PaddingValues) {
    val saved by settings.banner.collectAsState()
    val customVersion by settings.customBanner.collectAsState()
    val context = LocalContext.current
    var draft by remember { mutableStateOf(saved ?: YougramBanner()) }
    androidx.compose.runtime.LaunchedEffect(saved) { saved?.let { draft = it } }
    val badgeStyle by settings.badgeStyle.collectAsState()
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val photoRepo = LocalPhotoBannerRepository.current
    val ownId = photoRepo?.ownUserId?.collectAsState()?.value ?: 0L
    val ownPhoto = LocalPhotoBanners.current[ownId]
    val scope = rememberCoroutineScope()
    val badge = ownId in app.yougram.feature.badge.ui.LocalYougramUsers.current
    val checkBadge = app.yougram.feature.badge.ui.LocalBadgeChecker.current
    val writeBadge = app.yougram.feature.badge.ui.LocalBadgeWriter.current
    val writes = remember(ownId) { kotlinx.coroutines.sync.Mutex() }
    androidx.compose.runtime.LaunchedEffect(ownId) { checkBadge(ownId) }
    fun publish(value: Boolean) {
        scope.launch {
            val result = try {
                writes.withLock { writeBadge(ownId, value) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                BadgeSync.Failed
            }
            val message = when (result) {
                BadgeSync.Ok -> return@launch
                BadgeSync.TooLong -> tr("Недостаточно места в «О себе»")
                BadgeSync.Failed -> tr("Не удалось обновить значок. Попробуйте ещё раз")
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
    fun saveBanner(value: YougramBanner?) {
        settings.setBanner(value)
        if (badge) publish(true)
    }
    var confirmPhoto by remember(photoRepo) { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(photoRepo, ownId, draft.isPhoto) {
        if (draft.isPhoto) photoRepo?.request(ownId)
    }
    var uploading by remember { mutableStateOf(false) }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null || photoRepo == null) return@rememberLauncherForActivityResult
        uploading = true
        scope.launch {
            if (photoRepo.upload(uri)) {
                draft = draft.copy(pattern = YougramBanner.PATTERN_PHOTO)
                saveBanner(draft)
                Toast.makeText(context, tr("Фото-баннер сохранён"), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, tr("Не удалось загрузить фото"), Toast.LENGTH_SHORT).show()
            }
            uploading = false
        }
    }

    if (confirmPhoto) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmPhoto = false },
            title = { Text("Фотобаннер в Yougram Cloud") },
            text = { Text("Выбранное фото и ваш Telegram ID будут отправлены на сервер Yougram Cloud. Баннер будет доступен другим пользователям по ID.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    confirmPhoto = false
                    pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("Выбрать фото") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmPhoto = false }) { Text("Отмена") } },
        )
    }

    SettingsPageColumn(contentPadding) {
        // Превью баннера — главный объект страницы.
        val previewShape = RoundedCornerShape(28.dp)
        if (customVersion > 0L) {
            CustomBannerImage(customVersion, Modifier.fillMaxWidth().height(160.dp).clip(previewShape))
        } else if (draft.isPhoto && ownPhoto != null) {
            // Фото-баннер показывается в профиле на весь верх экрана (портрет 4:5) — превью повыше, с таким же затуханием.
            val fadeTo = MaterialTheme.colorScheme.surface
            Box(Modifier.fillMaxWidth().height(260.dp).clip(previewShape)) {
                PhotoBannerImage(ownPhoto, Modifier.fillMaxSize())
                Box(
                    Modifier.fillMaxSize().background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            0.45f to androidx.compose.ui.graphics.Color.Transparent,
                            1f to fadeTo,
                        ),
                    ),
                )
            }
        } else {
            ProfileBanner(draft, Modifier.fillMaxWidth().height(160.dp).clip(previewShape))
        }
        if (photoRepo != null && customVersion == 0L) {
            Button(
                onClick = { confirmPhoto = true },
                enabled = !uploading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (uploading) "Загрузка…" else if (draft.isPhoto) "Заменить фото" else "Своё фото") }
            if (draft.isPhoto) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            uploading = true
                            try {
                                if (photoRepo.remove()) {
                                    draft = draft.copy(pattern = 0)
                                    saveBanner(draft)
                                } else {
                                    Toast.makeText(context, tr("Не удалось удалить фото"), Toast.LENGTH_SHORT).show()
                                }
                            } finally {
                                uploading = false
                            }
                        }
                    },
                    enabled = !uploading,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Убрать фото") }
            }
        }
        if (customVersion > 0L) {
            // Выбор своей картинки убран; если она осталась от прежней версии — её можно только снять.
            OutlinedButton(
                onClick = {
                    deleteCustomBanner(context)
                    settings.setCustomBanner(0L)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Вернуться к шаблонам") }
        }

        SettingGroup {
            item {
                SwitchRow(
                    "Значок Yougram",
                    badge,
                    { v -> publish(v) },
                    subtitle = "Ставит метку в «О себе»: другие пользователи Yougram увидят значок у вашего имени",
                    icon = Icons.Filled.VerifiedUser,
                )
            }
        }

        SectionLabel("Значок рядом с именем")
        Plate {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(4) { style ->
                    val selected = badgeStyle == style
                    val corner by animateDpAsState(if (selected) 32.dp else 16.dp, spatial, label = "badgeCorner")
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(corner))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                            )
                            .clickable { settings.setBadgeStyle(style); if (badge) publish(true) }
                            .padding(vertical = 14.dp),
                    ) {
                        app.yougram.feature.badge.ui.BadgeStylePreview(style, Modifier.size(40.dp))
                        Text(
                            app.yougram.feature.badge.ui.BadgeStyleNames[style],
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }

        SectionLabel("Быстрые шаблоны")
        Plate {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Presets.forEach { preset ->
                    FilterChip(
                        colors = selectionChipColors(),
                        selected = draft == preset.banner,
                        onClick = { draft = preset.banner },
                        label = { Text(preset.name) },
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            }
        }

        SectionLabel("Цвет")
        Plate {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BannerPalettes.withIndex().forEach { (index, colors) ->
                    val selected = draft.palette == index
                    // Выбранный цвет из круга превращается в скруглённый квадрат с галочкой.
                    val corner by animateDpAsState(if (selected) 14.dp else 20.dp, spatial, label = "swatchCorner")
                    val shape = RoundedCornerShape(corner)
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(shape)
                            .background(Brush.linearGradient(listOf(colors.first, colors.second)))
                            .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
                            .clickable { draft = draft.copy(palette = index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Filled.Check, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        SectionLabel("Узор")
        Plate {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BannerPatternNames.forEachIndexed { index, name ->
                    FilterChip(
                        colors = selectionChipColors(),
                        selected = draft.pattern == index,
                        onClick = { draft = draft.copy(pattern = index) },
                        label = { Text(name) },
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            }
        }

        SectionLabel("Градиент")
        Plate {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BannerShapeNames.forEachIndexed { index, name ->
                    FilterChip(
                        colors = selectionChipColors(),
                        selected = draft.shape == index,
                        onClick = { draft = draft.copy(shape = index) },
                        label = { Text(name) },
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            }
        }

        Button(
            onClick = {
                saveBanner(draft)
                Toast.makeText(context, tr("Баннер сохранён"), Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) { Text("Применить") }
        if (saved != null) {
            OutlinedButton(
                onClick = { saveBanner(null) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Убрать баннер") }
        }

        Text(
            buildString {
                append(tr("Баннер записывается невидимыми символами в «О себе» (занимает 10 из 70 символов) "))
                append(tr("и виден только в Yougram: для остальных приложений профиль выглядит как обычно. "))
                append(tr("Если скрыть «О себе» в настройках приватности, баннер тоже станет невидим."))
                if (!badge) append(tr("\n\nСейчас значок Yougram выключен, поэтому баннер не публикуется. Включите его выше, чтобы опубликовать баннер."))
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}