package `in`.vaani.teacher.data

import android.content.Context
import `in`.vaani.engine.PauseSettings
import `in`.vaani.engine.TeacherStyle
import kotlinx.coroutines.flow.MutableStateFlow

data class Settings(
    val speed: Float = 1f,
    val pauses: PauseSettings = PauseSettings(),
    val announceBrackets: Boolean = false,
    val teacherStyle: TeacherStyle = TeacherStyle.OFF,
    val exactReading: Boolean = false,
    val intensity: Int = 50,
    val dark: Boolean = false,
    val textScale: Float = 1f,
    val hindiUi: Boolean = false,
    val showAvatar: Boolean = true,
    val guideSeen: Boolean = false,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    val flow = MutableStateFlow(load())

    /** The last document that was open. */
    var lastDoc: Long
        get() = prefs.getLong("lastDoc", 0)
        set(value) = prefs.edit().putLong("lastDoc", value).apply()

    fun set(s: Settings) {
        flow.value = s
        val p = s.pauses
        prefs.edit()
            .putFloat("speed", s.speed).putBoolean("brackets", s.announceBrackets)
            .putString("teacher", s.teacherStyle.name).putBoolean("exact", s.exactReading)
            .putInt("intensity", s.intensity).putBoolean("dark", s.dark)
            .putFloat("textScale", s.textScale).putBoolean("hindiUi", s.hindiUi)
            .putBoolean("avatar", s.showAvatar).putBoolean("guideSeen", s.guideSeen)
            .putString("pauses", listOf(p.comma, p.semicolon, p.stop, p.heading, p.paragraph, p.dash, p.bracket).joinToString(","))
            .apply()
    }

    private fun load(): Settings {
        val v = prefs.getString("pauses", null)?.split(',')?.mapNotNull { it.toIntOrNull() }
        val d = Settings()
        return Settings(
            speed = prefs.getFloat("speed", d.speed),
            pauses = if (v?.size == 7) PauseSettings(v[0], v[1], v[2], v[3], v[4], v[5], v[6]) else d.pauses,
            announceBrackets = prefs.getBoolean("brackets", false),
            teacherStyle = TeacherStyle.entries.firstOrNull { it.name == prefs.getString("teacher", null) } ?: d.teacherStyle,
            exactReading = prefs.getBoolean("exact", false),
            intensity = prefs.getInt("intensity", d.intensity),
            dark = prefs.getBoolean("dark", false),
            textScale = prefs.getFloat("textScale", d.textScale),
            hindiUi = prefs.getBoolean("hindiUi", false),
            showAvatar = prefs.getBoolean("avatar", true),
            guideSeen = prefs.getBoolean("guideSeen", false),
        )
    }
}
