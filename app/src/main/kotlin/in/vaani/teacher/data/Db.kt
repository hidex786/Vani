package `in`.vaani.teacher.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "lessons")
data class Lesson(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val text: String,
    val updated: Long = System.currentTimeMillis(),
)

/** [hinglish] entries map romanised Hindi to Devanagari; others change pronunciation. */
@Entity(tableName = "dictionary")
data class DictEntry(@PrimaryKey val word: String, val spoken: String, val hinglish: Boolean)

@Dao
interface AppDao {
    @Query("SELECT * FROM lessons ORDER BY updated DESC") fun lessons(): Flow<List<Lesson>>
    @Insert suspend fun add(lesson: Lesson)
    @Delete suspend fun delete(lesson: Lesson)

    @Query("SELECT * FROM dictionary ORDER BY word") fun dictionary(): Flow<List<DictEntry>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(entry: DictEntry)
    @Delete suspend fun delete(entry: DictEntry)
}

@Database(entities = [Lesson::class, DictEntry::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        fun open(context: Context): AppDb =
            Room.databaseBuilder(context.applicationContext, AppDb::class.java, "vaani.db").build()
    }
}
