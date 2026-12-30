package `in`.vaani.teacher

import android.app.Application
import `in`.vaani.teacher.data.AppDb
import `in`.vaani.teacher.data.DocStore
import `in`.vaani.teacher.data.SettingsStore
import `in`.vaani.teacher.speech.Player

class VaaniApp : Application() {
    val dao by lazy { AppDb.open(this).dao() }
    val settings by lazy { SettingsStore(this) }
    val player by lazy { Player(this, dao, DocStore(this), settings) }
}
