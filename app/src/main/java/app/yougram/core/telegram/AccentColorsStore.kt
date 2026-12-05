package app.yougram.core.telegram

import dev.g000sha256.tdl.TdlClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Цвет имени: RGB-значения (0xRRGGBB) для светлой и тёмной тем; пусто — встроенный цвет [builtIn]. */
data class NameColor(
    val id: Int,
    val builtIn: Int,
    val light: List<Int>,
    val dark: List<Int>,
    /** Минимальный уровень бустов канала, с которого цвет доступен. */
    val minChannelLevel: Int = 0,
)

/** Цвет профиля: фон шапки и цвета оформления для обеих тем. */
data class ProfileColor(
    val id: Int,
    val lightPalette: List<Int>,
    val lightBackground: List<Int>,
    val darkPalette: List<Int>,
    val darkBackground: List<Int>,
    val minSupergroupLevel: Int = 0,
    val minChannelLevel: Int = 0,
)

/**
 * Палитры цветов имени и профиля, которые TDLib присылает обновлениями updateAccentColors и
 * updateProfileAccentColors сразу после входа. Все обращения к этим DTO — только здесь.
 */
class AccentColorsStore {
    private val _name = MutableStateFlow<List<NameColor>>(emptyList())
    val nameColors: StateFlow<List<NameColor>> = _name.asStateFlow()

    private val _nameAvailable = MutableStateFlow<Set<Int>>(emptySet())
    val nameAvailable: StateFlow<Set<Int>> = _nameAvailable.asStateFlow()

    private val _profile = MutableStateFlow<List<ProfileColor>>(emptyList())
    val profileColors: StateFlow<List<ProfileColor>> = _profile.asStateFlow()

    private val _profileAvailable = MutableStateFlow<Set<Int>>(emptySet())
    val profileAvailable: StateFlow<Set<Int>> = _profileAvailable.asStateFlow()

    /** Запускать из корутины, которая живёт всё время работы клиента (по одной на каждое обновление). */
    suspend fun collectName(client: TdlClient) {
        client.accentColorsUpdates.collect { u ->
            _name.value = u.colors.map { c ->
                NameColor(
                    c.id, c.builtInAccentColorId, c.lightThemeColors.toList(), c.darkThemeColors.toList(),
                    c.minChannelChatBoostLevel,
                )
            }
            _nameAvailable.value = u.availableAccentColorIds.toSet()
        }
    }

    suspend fun collectProfile(client: TdlClient) {
        client.profileAccentColorsUpdates.collect { u ->
            _profile.value = u.colors.map { c ->
                ProfileColor(
                    c.id,
                    c.lightThemeColors.paletteColors.toList(), c.lightThemeColors.backgroundColors.toList(),
                    c.darkThemeColors.paletteColors.toList(), c.darkThemeColors.backgroundColors.toList(),
                    c.minSupergroupChatBoostLevel, c.minChannelChatBoostLevel,
                )
            }
            _profileAvailable.value = u.availableAccentColorIds.toSet()
        }
    }
}