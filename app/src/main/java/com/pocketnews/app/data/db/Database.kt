package com.pocketnews.app.data.db

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** Headlines cached from the last refresh of each source (so the app opens instantly / offline). */
@Entity(tableName = "feed_items", indices = [Index("sourceId"), Index("publishedAt")])
data class FeedItemEntity(
    @PrimaryKey val id: String,
    val sourceId: String,
    val title: String,
    val summary: String,
    val link: String,
    val imageUrl: String?,
    val author: String?,
    val publishedAt: Long?,
    val fetchedAt: Long,
    val imageResolved: Boolean,
)

/** Articles the user saved, including their extracted text for offline reading. */
@Entity(tableName = "saved_articles", indices = [Index("savedAt")])
data class SavedArticleEntity(
    @PrimaryKey val id: String,
    val sourceId: String,
    val sourceName: String,
    val language: String,
    val region: String,
    val country: String,
    val title: String,
    val summary: String,
    val link: String,
    val imageUrl: String?,
    val author: String?,
    val publishedAt: Long?,
    val savedAt: Long,
    val content: String?,
    /** 0 = pending, 1 = ready, 2 = failed */
    val contentStatus: Int,
    val note: String?,
)

/** Feeds the user added by URL. */
@Entity(tableName = "custom_sources")
data class CustomSourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val feedUrl: String,
    val language: String,
    val region: String,
    val addedAt: Long,
    @ColumnInfo(defaultValue = "TOP") val category: String = "TOP",
)

@Dao
interface FeedDao {
    @Query("SELECT * FROM feed_items ORDER BY COALESCE(publishedAt, 0) DESC, fetchedAt DESC")
    fun observeAll(): Flow<List<FeedItemEntity>>

    @Query("SELECT * FROM feed_items WHERE sourceId = :sourceId ORDER BY COALESCE(publishedAt, 0) DESC")
    fun observeBySource(sourceId: String): Flow<List<FeedItemEntity>>

    @Query("SELECT * FROM feed_items WHERE id = :id")
    suspend fun get(id: String): FeedItemEntity?

    @Query("SELECT * FROM feed_items WHERE id = :id")
    fun observe(id: String): Flow<FeedItemEntity?>

    @Query("SELECT id, imageUrl, imageResolved FROM feed_items WHERE id IN (:ids)")
    suspend fun imageStates(ids: List<String>): List<ImageState>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FeedItemEntity>)

    @Query("DELETE FROM feed_items WHERE sourceId = :sourceId")
    suspend fun deleteBySource(sourceId: String)

    @Query("DELETE FROM feed_items")
    suspend fun clear()

    @Query("DELETE FROM feed_items WHERE fetchedAt < :before")
    suspend fun deleteFetchedBefore(before: Long)

    @Query("UPDATE feed_items SET imageUrl = :imageUrl, imageResolved = 1 WHERE id = :id")
    suspend fun setImage(id: String, imageUrl: String?)

    @Transaction
    suspend fun replaceSource(sourceId: String, items: List<FeedItemEntity>) {
        // Keep images we already discovered for articles that are still in the feed.
        val known = imageStates(items.map { it.id }).associateBy { it.id }
        deleteBySource(sourceId)
        insertAll(
            items.map { item ->
                val k = known[item.id]
                if (item.imageUrl == null && k != null && k.imageResolved) {
                    item.copy(imageUrl = k.imageUrl, imageResolved = true)
                } else item
            },
        )
    }
}

data class ImageState(val id: String, val imageUrl: String?, val imageResolved: Boolean)

/**
 * What the Pocket card of saved stories shows of a saved story: no text and no note, so those are
 * never read for it.
 */
data class SavedStory(
    val id: String,
    val sourceName: String,
    val title: String,
    val publishedAt: Long?,
    val savedAt: Long,
)

@Dao
interface SavedDao {
    @Query("SELECT * FROM saved_articles ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<SavedArticleEntity>>

    @Query("SELECT id, sourceName, title, publishedAt, savedAt FROM saved_articles ORDER BY savedAt DESC LIMIT :limit")
    suspend fun newest(limit: Int): List<SavedStory>

    @Query("SELECT id, sourceName, title, publishedAt, savedAt FROM saved_articles ORDER BY savedAt DESC LIMIT :limit")
    fun observeNewest(limit: Int): Flow<List<SavedStory>>

    @Query("SELECT id FROM saved_articles")
    fun observeIds(): Flow<List<String>>

    @Query("SELECT * FROM saved_articles WHERE id = :id")
    suspend fun get(id: String): SavedArticleEntity?

    @Query("SELECT * FROM saved_articles WHERE id = :id")
    fun observe(id: String): Flow<SavedArticleEntity?>

    @Query("SELECT * FROM saved_articles WHERE contentStatus = 0")
    suspend fun pending(): List<SavedArticleEntity>

    @Upsert
    suspend fun upsert(item: SavedArticleEntity)

    @Query("DELETE FROM saved_articles WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE saved_articles SET content = :content, contentStatus = :status, imageUrl = COALESCE(imageUrl, :imageUrl) WHERE id = :id")
    suspend fun setContent(id: String, content: String?, status: Int, imageUrl: String?)

    @Query("UPDATE saved_articles SET note = :note WHERE id = :id")
    suspend fun setNote(id: String, note: String?)
}

@Dao
interface CustomSourceDao {
    @Query("SELECT * FROM custom_sources ORDER BY addedAt")
    fun observeAll(): Flow<List<CustomSourceEntity>>

    @Upsert
    suspend fun upsert(source: CustomSourceEntity)

    @Query("DELETE FROM custom_sources WHERE id = :id")
    suspend fun delete(id: String)
}

@Database(
    entities = [FeedItemEntity::class, SavedArticleEntity::class, CustomSourceEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class PocketNewsDatabase : RoomDatabase() {
    abstract fun feedDao(): FeedDao
    abstract fun savedDao(): SavedDao
    abstract fun customSourceDao(): CustomSourceDao

    companion object {
        fun create(context: Context): PocketNewsDatabase =
            Room.databaseBuilder(context, PocketNewsDatabase::class.java, "pocketnews.db")
                .addMigrations(MIGRATION_1_2)
                .build()

        /** v1.1: custom feeds get a category (saved articles and settings are untouched). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `custom_sources` ADD COLUMN `category` TEXT NOT NULL DEFAULT 'TOP'")
            }
        }
    }
}
