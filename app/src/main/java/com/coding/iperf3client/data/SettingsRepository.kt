package com.coding.iperf3client.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.coding.iperf3client.iperf.TestConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

enum class ThemeMode { System, Light, Dark }

enum class SpeedUnit { BitsPerSecond, BytesPerSecond }

data class Settings(
    val themeMode: ThemeMode = ThemeMode.System,
    val pureBlack: Boolean = false,
    val dynamicColor: Boolean = false,
    val animatedBackground: Boolean = true,
    val speedUnit: SpeedUnit = SpeedUnit.BitsPerSecond,
)

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
    private val store = context.settingsStore
    private val json = Json {
        ignoreUnknownKeys = true
        // What is stored must not change its meaning when a default does
        encodeDefaults = true
    }

    val settings: Flow<Settings> = store.data.map { it.toSettings() }.distinctUntilChanged()

    suspend fun update(transform: (Settings) -> Settings) {
        store.edit { preferences ->
            val settings = transform(preferences.toSettings())
            preferences[Keys.themeMode] = settings.themeMode.name
            preferences[Keys.pureBlack] = settings.pureBlack
            preferences[Keys.dynamicColor] = settings.dynamicColor
            preferences[Keys.animatedBackground] = settings.animatedBackground
            preferences[Keys.speedUnit] = settings.speedUnit.name
        }
    }

    /** The setup of the last test that was started, to pick up from on the next launch. */
    suspend fun lastConfig(): TestConfig? = store.data.first()[Keys.lastConfig]?.let {
        try {
            json.decodeFromString<TestConfig>(it)
        } catch (_: SerializationException) {
            null
        }
    }

    suspend fun saveLastConfig(config: TestConfig) {
        store.edit { it[Keys.lastConfig] = json.encodeToString(config) }
    }

    private fun Preferences.toSettings(): Settings {
        val defaults = Settings()
        return Settings(
            themeMode = enumOrDefault(this[Keys.themeMode], defaults.themeMode),
            pureBlack = this[Keys.pureBlack] ?: defaults.pureBlack,
            dynamicColor = this[Keys.dynamicColor] ?: defaults.dynamicColor,
            animatedBackground = this[Keys.animatedBackground] ?: defaults.animatedBackground,
            speedUnit = enumOrDefault(this[Keys.speedUnit], defaults.speedUnit),
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val pureBlack = booleanPreferencesKey("pure_black")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val animatedBackground = booleanPreferencesKey("animated_background")
        val speedUnit = stringPreferencesKey("speed_unit")
        val lastConfig = stringPreferencesKey("last_config")
    }
}
