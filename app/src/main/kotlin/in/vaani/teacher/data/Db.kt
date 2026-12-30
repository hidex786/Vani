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
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** A text in the library. [page] and [segment] are where reading stopped. */
@Entity(tableName = "docs")
data class Doc(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val chars: Long = 0,
    val pages: Int = 0,
    val page: Int = 0,
    val segment: Int = 0,
    val opened: Long = System.currentTimeMillis(),
)

@Entity(tableName = "bookmarks")
data class Bookmark(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val docId: Long,
    val page: Int,
    val segment: Int,
    val label: String,
)

/** [hinglish] entries map romanised Hindi to Devanagari; others change pronunciation. */
@Entity(tableName = "dictionary")
data class DictEntry(@PrimaryKey val word: String, val spoken: String, val hinglish: Boolean)

@Dao
interface AppDao {
    @Query("SELECT * FROM docs ORDER BY opened DESC") fun docs(): Flow<List<Doc>>
    @Query("SELECT * FROM docs WHERE id = :id") suspend fun doc(id: Long): Doc?
    @Insert suspend fun add(doc: Doc): Long
    @Update suspend fun update(doc: Doc)
    @Query("UPDATE docs SET page = :page, segment = :segment WHERE id = :id")
    suspend fun savePosition(id: Long, page: Int, segment: Int)
    @Delete suspend fun delete(doc: Doc)

    @Query("SELECT * FROM bookmarks ORDER BY docId, page, segment") fun bookmarks(): Flow<List<Bookmark>>
    @Insert suspend fun add(bookmark: Bookmark)
    @Delete suspend fun delete(bookmark: Bookmark)
    @Query("DELETE FROM bookmarks WHERE docId = :docId") suspend fun deleteBookmarks(docId: Long)

    @Query("SELECT * FROM dictionary ORDER BY word") fun dictionary(): Flow<List<DictEntry>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(entry: DictEntry)
    @Delete suspend fun delete(entry: DictEntry)
}

@Database(entities = [Doc::class, Bookmark::class, DictEntry::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        fun open(context: Context): AppDb =
            Room.databaseBuilder(context.applicationContext, AppDb::class.java, "library.db").build()
    }
}
