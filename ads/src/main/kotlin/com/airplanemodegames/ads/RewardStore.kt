package com.airplanemodegames.ads

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Unlockable Hub & ambiance background themes.
 * Stored as raw ARGB hex Longs so `:ads` stays lightweight without depending on Compose UI.
 */
enum class AppThemeSkin(
    val id: String,
    val isFreeDefault: Boolean,
    val bgDeepArgb: Long,
    val bgMidArgb: Long,
    val surfaceArgb: Long,
    val accentArgb: Long,
    val glowArgb: Long
) {
    MIDNIGHT_COCKPIT(
        id = "midnight_cockpit",
        isFreeDefault = true,
        bgDeepArgb = 0xFF060A14,
        bgMidArgb = 0xFF0D1528,
        surfaceArgb = 0xFF141E36,
        accentArgb = 0xFFF59E0B,
        glowArgb = 0xFF38BDF8
    ),
    SUNSET_WINDOW(
        id = "sunset_window",
        isFreeDefault = false,
        bgDeepArgb = 0xFF140914,
        bgMidArgb = 0xFF2B1224,
        surfaceArgb = 0xFF38192E,
        accentArgb = 0xFFFB7185,
        glowArgb = 0xFFF59E0B
    ),
    EMERALD_CASINO(
        id = "emerald_casino",
        isFreeDefault = false,
        bgDeepArgb = 0xFF041410,
        bgMidArgb = 0xFF0B2B22,
        surfaceArgb = 0xFF123B2F,
        accentArgb = 0xFF34D399,
        glowArgb = 0xFFFBBF24
    ),
    AURORA_BOREALIS(
        id = "aurora_borealis",
        isFreeDefault = false,
        bgDeepArgb = 0xFF050E1A,
        bgMidArgb = 0xFF0B2239,
        surfaceArgb = 0xFF13304F,
        accentArgb = 0xFF22D3EE,
        glowArgb = 0xFFA78BFA
    ),
    WARM_WALNUT(
        id = "warm_walnut",
        isFreeDefault = false,
        bgDeepArgb = 0xFF120A07,
        bgMidArgb = 0xFF26150E,
        surfaceArgb = 0xFF361F15,
        accentArgb = 0xFFFB923C,
        glowArgb = 0xFFFBBF24
    );

    companion object {
        fun fromId(id: String?): AppThemeSkin =
            entries.firstOrNull { it.id == id } ?: MIDNIGHT_COCKPIT
    }
}

/**
 * Unlockable playing-card back & Okey deck tile skins.
 */
enum class TableSkin(
    val id: String,
    val isFreeDefault: Boolean,
    val gradientStartArgb: Long,
    val gradientEndArgb: Long,
    val trimArgb: Long
) {
    ROYAL_COBALT(
        id = "royal_cobalt",
        isFreeDefault = true,
        gradientStartArgb = 0xFF0284C7,
        gradientEndArgb = 0xFF1E3A8A,
        trimArgb = 0xFFFFFFFF
    ),
    CRIMSON_VELVET(
        id = "crimson_velvet",
        isFreeDefault = false,
        gradientStartArgb = 0xFFBE123C,
        gradientEndArgb = 0xFF4C0519,
        trimArgb = 0xFFFBBF24
    ),
    OBSIDIAN_GOLD(
        id = "obsidian_gold",
        isFreeDefault = false,
        gradientStartArgb = 0xFF334155,
        gradientEndArgb = 0xFF020617,
        trimArgb = 0xFFF59E0B
    ),
    EMERALD_ROYAL(
        id = "emerald_royal",
        isFreeDefault = false,
        gradientStartArgb = 0xFF059669,
        gradientEndArgb = 0xFF022C22,
        trimArgb = 0xFFFDE68A
    );

    companion object {
        fun fromId(id: String?): TableSkin =
            entries.firstOrNull { it.id == id } ?: ROYAL_COBALT
    }
}

/**
 * Local offline-first persistence for rewarded unlocks:
 * - Hub / ambiance themes ([AppThemeSkin])
 * - Card & tile deck skins ([TableSkin])
 * - 24-Hour Ad-Free Flight Pass ([flightPassExpiresAtMillis])
 */
object RewardStore {
    private const val PREFS_NAME = "airplane_mode_rewards"
    private const val KEY_UNLOCKED_THEMES = "unlocked_themes"
    private const val KEY_SELECTED_THEME = "selected_theme"
    private const val KEY_UNLOCKED_SKINS = "unlocked_table_skins"
    private const val KEY_SELECTED_SKIN = "selected_table_skin"
    private const val KEY_FLIGHT_PASS_UNTIL = "flight_pass_until_ms"

    const val FLIGHT_PASS_DURATION_MS: Long = 24L * 60L * 60L * 1000L

    @Volatile
    private var initialized = false

    private val _unlockedThemes = MutableStateFlow(setOf(AppThemeSkin.MIDNIGHT_COCKPIT))
    val unlockedThemes: StateFlow<Set<AppThemeSkin>> = _unlockedThemes.asStateFlow()

    private val _selectedTheme = MutableStateFlow(AppThemeSkin.MIDNIGHT_COCKPIT)
    val selectedTheme: StateFlow<AppThemeSkin> = _selectedTheme.asStateFlow()

    private val _unlockedTableSkins = MutableStateFlow(setOf(TableSkin.ROYAL_COBALT))
    val unlockedTableSkins: StateFlow<Set<TableSkin>> = _unlockedTableSkins.asStateFlow()

    private val _selectedTableSkin = MutableStateFlow(TableSkin.ROYAL_COBALT)
    val selectedTableSkin: StateFlow<TableSkin> = _selectedTableSkin.asStateFlow()

    private val _flightPassExpiresAtMillis = MutableStateFlow(0L)
    val flightPassExpiresAtMillis: StateFlow<Long> = _flightPassExpiresAtMillis.asStateFlow()

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

            val savedThemes = prefs.getStringSet(KEY_UNLOCKED_THEMES, null)
                ?.map { AppThemeSkin.fromId(it) }
                ?.toSet()
                .orEmpty() + AppThemeSkin.MIDNIGHT_COCKPIT
            _unlockedThemes.value = savedThemes
            val chosenTheme = AppThemeSkin.fromId(prefs.getString(KEY_SELECTED_THEME, null))
            _selectedTheme.value = if (chosenTheme in savedThemes) chosenTheme else AppThemeSkin.MIDNIGHT_COCKPIT

            val savedSkins = prefs.getStringSet(KEY_UNLOCKED_SKINS, null)
                ?.map { TableSkin.fromId(it) }
                ?.toSet()
                .orEmpty() + TableSkin.ROYAL_COBALT
            _unlockedTableSkins.value = savedSkins
            val chosenSkin = TableSkin.fromId(prefs.getString(KEY_SELECTED_SKIN, null))
            _selectedTableSkin.value = if (chosenSkin in savedSkins) chosenSkin else TableSkin.ROYAL_COBALT

            _flightPassExpiresAtMillis.value = prefs.getLong(KEY_FLIGHT_PASS_UNTIL, 0L)
            initialized = true
        }
    }

    fun isFlightPassActive(nowMillis: Long = System.currentTimeMillis()): Boolean =
        _flightPassExpiresAtMillis.value > nowMillis

    fun remainingFlightPassMinutes(nowMillis: Long = System.currentTimeMillis()): Long {
        val diff = _flightPassExpiresAtMillis.value - nowMillis
        return if (diff <= 0L) 0L else (diff + 59_999L) / 60_000L
    }

    fun activateFlightPass24h(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        val base = maxOf(nowMillis, _flightPassExpiresAtMillis.value)
        val expiresAt = base + FLIGHT_PASS_DURATION_MS
        _flightPassExpiresAtMillis.value = expiresAt
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_FLIGHT_PASS_UNTIL, expiresAt)
            .apply()
    }

    fun unlockAndSelectTheme(context: Context, theme: AppThemeSkin) {
        val updated = _unlockedThemes.value + theme
        _unlockedThemes.value = updated
        _selectedTheme.value = theme
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_UNLOCKED_THEMES, updated.map { it.id }.toSet())
            .putString(KEY_SELECTED_THEME, theme.id)
            .apply()
    }

    fun selectTheme(context: Context, theme: AppThemeSkin) {
        if (theme !in _unlockedThemes.value) return
        _selectedTheme.value = theme
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED_THEME, theme.id)
            .apply()
    }

    fun unlockAndSelectTableSkin(context: Context, skin: TableSkin) {
        val updated = _unlockedTableSkins.value + skin
        _unlockedTableSkins.value = updated
        _selectedTableSkin.value = skin
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_UNLOCKED_SKINS, updated.map { it.id }.toSet())
            .putString(KEY_SELECTED_SKIN, skin.id)
            .apply()
    }

    fun selectTableSkin(context: Context, skin: TableSkin) {
        if (skin !in _unlockedTableSkins.value) return
        _selectedTableSkin.value = skin
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED_SKIN, skin.id)
            .apply()
    }

    // Test-only helpers
    internal fun setFlightPassForTest(expiresAtMillis: Long) {
        _flightPassExpiresAtMillis.value = expiresAtMillis
    }
}
