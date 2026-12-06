package com.example.enkkaufsliste.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Entity(tableName = "lists")
data class ShoppingList(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val remoteId: String? = null,
    val name: String,
    val color: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val metaDirty: Boolean = true,
    val cursor: Long = 0L
)

@Entity(tableName = "items")
data class ShoppingItem(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val listId: String,
    val name: String,
    val quantity: String = "1",
    val checked: Boolean = false,
    val deleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

data class OpenCount(val listId: String, val cnt: Int)

@Dao
interface ItemDao {
    // Listen
    @Query("SELECT * FROM lists ORDER BY name COLLATE NOCASE")
    fun observeLists(): Flow<List<ShoppingList>>

    @Query("SELECT * FROM lists")
    suspend fun getLists(): List<ShoppingList>

    @Query("SELECT * FROM lists WHERE id = :id")
    suspend fun getList(id: String): ShoppingList?

    @Query("SELECT * FROM lists WHERE remoteId = :remoteId")
    suspend fun getListByRemoteId(remoteId: String): ShoppingList?

    @Upsert
    suspend fun upsertList(list: ShoppingList)

    @Query("DELETE FROM lists WHERE id = :id")
    suspend fun deleteList(id: String)

    @Query("SELECT listId, COUNT(*) AS cnt FROM items WHERE deleted = 0 AND checked = 0 GROUP BY listId")
    fun observeOpenCounts(): Flow<List<OpenCount>>

    // Artikel
    @Query("SELECT * FROM items WHERE listId = :listId AND deleted = 0 ORDER BY checked ASC, updatedAt DESC")
    fun observeItems(listId: String): Flow<List<ShoppingItem>>

    @Upsert
    suspend fun upsert(item: ShoppingItem)

    @Query("UPDATE items SET checked = :checked, updatedAt = :now, dirty = 1 WHERE id = :id")
    suspend fun setChecked(id: String, checked: Boolean, now: Long)

    @Query("UPDATE items SET deleted = 1, updatedAt = :now, dirty = 1 WHERE id = :id")
    suspend fun markDeleted(id: String, now: Long)

    @Query("UPDATE items SET deleted = 1, updatedAt = :now, dirty = 1 WHERE listId = :listId AND checked = 1 AND deleted = 0")
    suspend fun clearChecked(listId: String, now: Long)

    @Query("SELECT DISTINCT name FROM items WHERE name LIKE :prefix || '%' ORDER BY name LIMIT 5")
    suspend fun suggestions(prefix: String): List<String>

    @Query("SELECT * FROM items WHERE listId = :listId AND dirty = 1")
    suspend fun getDirty(listId: String): List<ShoppingItem>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getById(id: String): ShoppingItem?

    @Query("UPDATE items SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markClean(id: String, updatedAt: Long)

    @Query("UPDATE items SET dirty = 1 WHERE listId = :listId")
    suspend fun markAllDirty(listId: String)

    @Query("DELETE FROM items WHERE listId = :listId")
    suspend fun deleteItemsOf(listId: String)

    @Query("UPDATE items SET name = :name, quantity = :quantity, updatedAt = :now, dirty = 1 WHERE id = :id")
    suspend fun updateText(id: String, name: String, quantity: String, now: Long)
}

@Database(entities = [ShoppingList::class, ShoppingItem::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "einkaufsliste.db"
            ).fallbackToDestructiveMigration(true).build().also { instance = it }
        }
    }
}