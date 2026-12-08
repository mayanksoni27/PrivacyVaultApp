package com.privacyvault.app.data.db

import androidx.room.ColumnInfo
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
import kotlinx.coroutines.flow.Flow

/** space: 0 = real vault, 1 = decoy vault. Sensitive text columns hold AES-GCM ciphertext. deletedAt: 0 = active, >0 = in Bin. */

@Entity(tableName = "vault_files")
data class VaultFileEntity(
    @PrimaryKey val id: String,
    val space: Int,
    val category: Int,
    val nameEnc: String,
    val mime: String,
    val size: Long,
    val isVideo: Boolean,
    val hasThumb: Boolean,
    val addedAt: Long,
    val deletedAt: Long = 0L,
    @ColumnInfo(defaultValue = "0") val favorite: Boolean = false
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val space: Int,
    val titleEnc: String,
    val bodyEnc: String,
    val color: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long = 0L,
    @ColumnInfo(defaultValue = "0") val pinned: Boolean = false
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val space: Int,
    val nameEnc: String,
    val phoneEnc: String,
    val createdAt: Long,
    val deletedAt: Long = 0L,
    @ColumnInfo(defaultValue = "''") val emailEnc: String = "",
    @ColumnInfo(defaultValue = "0") val favorite: Boolean = false
)

@Entity(tableName = "intruder_logs")
data class IntruderEntity(
    @PrimaryKey val id: String,
    val takenAt: Long
)

@Dao
interface FileDao {
    @Query("SELECT * FROM vault_files WHERE space = :space AND category = :cat AND deletedAt = 0")
    fun observe(space: Int, cat: Int): Flow<List<VaultFileEntity>>

    @Query("SELECT * FROM vault_files WHERE space = :space AND deletedAt > 0")
    fun observeTrash(space: Int): Flow<List<VaultFileEntity>>

    @Query("SELECT COUNT(*) FROM vault_files WHERE space = :space AND category = :cat AND deletedAt = 0")
    fun count(space: Int, cat: Int): Flow<Int>

    @Query("SELECT COUNT(*) FROM vault_files WHERE space = :space AND deletedAt > 0")
    fun trashCount(space: Int): Flow<Int>

    @Query("SELECT COALESCE(SUM(size), 0) FROM vault_files WHERE space = :space AND deletedAt = 0")
    fun totalSize(space: Int): Flow<Long>

    @Query("SELECT * FROM vault_files WHERE id = :id")
    suspend fun get(id: String): VaultFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: VaultFileEntity)

    @Query("UPDATE vault_files SET deletedAt = :t WHERE id = :id")
    suspend fun setDeleted(id: String, t: Long)

    @Query("UPDATE vault_files SET favorite = :f WHERE id = :id")
    suspend fun setFavorite(id: String, f: Boolean)

    @Query("UPDATE vault_files SET nameEnc = :n WHERE id = :id")
    suspend fun rename(id: String, n: String)

    @Query("DELETE FROM vault_files WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM vault_files WHERE deletedAt > 0 AND deletedAt < :before")
    suspend fun expired(before: Long): List<VaultFileEntity>
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE space = :space AND deletedAt = 0 ORDER BY updatedAt DESC")
    fun observe(space: Int): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE space = :space AND deletedAt > 0")
    fun observeTrash(space: Int): Flow<List<NoteEntity>>

    @Query("SELECT COUNT(*) FROM notes WHERE space = :space AND deletedAt = 0")
    fun count(space: Int): Flow<Int>

    @Query("SELECT COUNT(*) FROM notes WHERE space = :space AND deletedAt > 0")
    fun trashCount(space: Int): Flow<Int>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun get(id: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: NoteEntity): Long

    @Query("UPDATE notes SET titleEnc = :t, bodyEnc = :b, color = :c, pinned = :p, updatedAt = :u WHERE id = :id")
    suspend fun update(id: Long, t: String, b: String, c: Int, p: Boolean, u: Long)

    @Query("UPDATE notes SET deletedAt = :t WHERE id = :id")
    suspend fun setDeleted(id: Long, t: Long)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM notes WHERE deletedAt > 0 AND deletedAt < :before")
    suspend fun deleteExpired(before: Long)
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts WHERE space = :space AND deletedAt = 0")
    fun observe(space: Int): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE space = :space AND deletedAt > 0")
    fun observeTrash(space: Int): Flow<List<ContactEntity>>

    @Query("SELECT COUNT(*) FROM contacts WHERE space = :space AND deletedAt = 0")
    fun count(space: Int): Flow<Int>

    @Query("SELECT COUNT(*) FROM contacts WHERE space = :space AND deletedAt > 0")
    fun trashCount(space: Int): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: ContactEntity): Long

    @Query("UPDATE contacts SET nameEnc = :n, phoneEnc = :p, emailEnc = :e WHERE id = :id")
    suspend fun update(id: Long, n: String, p: String, e: String)

    @Query("UPDATE contacts SET favorite = :f WHERE id = :id")
    suspend fun setFavorite(id: Long, f: Boolean)

    @Query("UPDATE contacts SET deletedAt = :t WHERE id = :id")
    suspend fun setDeleted(id: Long, t: Long)

    @Query("DELETE FROM contacts WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM contacts WHERE deletedAt > 0 AND deletedAt < :before")
    suspend fun deleteExpired(before: Long)
}

@Dao
interface IntruderDao {
    @Query("SELECT * FROM intruder_logs ORDER BY takenAt DESC")
    fun observe(): Flow<List<IntruderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: IntruderEntity)

    @Query("DELETE FROM intruder_logs WHERE id = :id")
    suspend fun delete(id: String)
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE vault_files ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE notes ADD COLUMN pinned INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE contacts ADD COLUMN emailEnc TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE contacts ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0")
    }
}

@Database(
    entities = [VaultFileEntity::class, NoteEntity::class, ContactEntity::class, IntruderEntity::class],
    version = 2,
    exportSchema = false
)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun fileDao(): FileDao
    abstract fun noteDao(): NoteDao
    abstract fun contactDao(): ContactDao
    abstract fun intruderDao(): IntruderDao
}
