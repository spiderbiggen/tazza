package com.spiderbiggen.tazza.data.storage

import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.RoomDatabase

/** A row as the API sent it. Replacing it gives it a new, higher [position]. */
@Entity(tableName = "stored_row", indices = [Index("kind", "id", unique = true)])
internal data class StoredRow(
    val kind: String,
    val id: String,
    val json: String,
    @PrimaryKey(autoGenerate = true) val position: Long = 0,
)

/** An edit that the server does not have yet. They are sent in the order of their [position]. */
@Entity(tableName = "waiting_edit", indices = [Index("id", unique = true)])
internal data class StoredEdit(
    val id: String,
    val kind: String,
    val rowId: String,
    val path: String,
    val body: String?,
    val madeAt: String,
    @PrimaryKey(autoGenerate = true) val position: Long = 0,
)

/** A single value, such as the cursor of the last sync. */
@Entity(tableName = "stored_value")
internal data class StoredText(@PrimaryKey val name: String, val value: String)

@Dao
internal interface RowDao {
    @Query("SELECT json FROM stored_row WHERE kind = :kind ORDER BY position")
    suspend fun all(kind: String): List<String>

    @Query("SELECT json FROM stored_row WHERE kind = :kind AND id = :id")
    suspend fun find(kind: String, id: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(row: StoredRow)

    @Query("DELETE FROM stored_row WHERE kind = :kind AND id = :id")
    suspend fun delete(kind: String, id: String)

    @Query("DELETE FROM stored_row WHERE kind = :kind") suspend fun deleteAll(kind: String)

    @Query("DELETE FROM stored_row") suspend fun clear()
}

@Dao
internal interface EditDao {
    @Query("SELECT * FROM waiting_edit ORDER BY position") suspend fun all(): List<StoredEdit>

    @Insert suspend fun add(edit: StoredEdit)

    @Query("DELETE FROM waiting_edit WHERE id = :id") suspend fun delete(id: String)

    @Query("DELETE FROM waiting_edit") suspend fun clear()
}

@Dao
internal interface ValueDao {
    @Query("SELECT value FROM stored_value WHERE name = :name")
    suspend fun find(name: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(value: StoredText)

    @Query("DELETE FROM stored_value WHERE name = :name") suspend fun delete(name: String)

    @Query("DELETE FROM stored_value") suspend fun clear()
}

/** The tables of [RoomLocalStore]. Its schema is in `schemas`, to test later migrations with. */
@Database(entities = [StoredRow::class, StoredEdit::class, StoredText::class], version = 1)
internal abstract class LocalDatabase : RoomDatabase() {
    abstract fun rows(): RowDao

    abstract fun edits(): EditDao

    abstract fun values(): ValueDao
}
