package app.acqua

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Una riga per bevuta: il timestamp è l'identificativo, come nella sync
@Entity(tableName = "entries")
data class EntryRow(@PrimaryKey val ts: Long, val ml: Int, val kind: Int, val productName: String? = null)

@Entity(tableName = "deleted_entries")
data class DeletedEntryRow(@PrimaryKey val ts: Long)

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries ORDER BY ts")
    fun all(): List<EntryRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(rows: List<EntryRow>)

    @Query("DELETE FROM entries WHERE ts IN (:ts)")
    fun deleteAll(ts: List<Long>)

    @Query("SELECT ts FROM deleted_entries")
    fun deleted(): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun markDeleted(rows: List<DeletedEntryRow>)
}

@Database(entities = [EntryRow::class, DeletedEntryRow::class], version = 3, exportSchema = false)
abstract class AcquaDb : RoomDatabase() {
    abstract fun entries(): EntryDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE entries ADD COLUMN productName TEXT")
            }
        }
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS deleted_entries (ts INTEGER NOT NULL PRIMARY KEY)")
            }
        }
    }
}
