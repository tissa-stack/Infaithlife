package com.infaithlife.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.infaithlife.android.data.local.entity.UserCollectionSummaryEntity
import com.infaithlife.android.data.local.entity.UserSavedContentMetaEntity
import com.infaithlife.android.data.local.entity.UserSavedVerseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserSavedContentDao {

    @Query(
        """
        SELECT * FROM user_saved_verse
        WHERE ownerKey = :ownerKey
        ORDER BY createdAt DESC, id DESC
        """,
    )
    fun observeSavedVerses(ownerKey: String): Flow<List<UserSavedVerseEntity>>

    @Query(
        """
        SELECT * FROM user_collection_summary
        WHERE ownerKey = :ownerKey
        ORDER BY listOrdinal ASC
        """,
    )
    fun observeCollectionSummaries(ownerKey: String): Flow<List<UserCollectionSummaryEntity>>

    @Query(
        """
        SELECT collectionId FROM user_collection_summary
        WHERE ownerKey = :ownerKey
        ORDER BY listOrdinal ASC
        """,
    )
    suspend fun getCollectionIdsOrdered(ownerKey: String): List<String>

    @Query(
        """
        SELECT * FROM user_collection_summary
        WHERE ownerKey = :ownerKey AND collectionId = :collectionId
        LIMIT 1
        """,
    )
    suspend fun getCollectionSummary(ownerKey: String, collectionId: String): UserCollectionSummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollectionSummary(row: UserCollectionSummaryEntity)

    @Query("SELECT * FROM user_saved_content_meta WHERE ownerKey = :ownerKey LIMIT 1")
    fun observeMeta(ownerKey: String): Flow<UserSavedContentMetaEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeta(meta: UserSavedContentMetaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedVerses(rows: List<UserSavedVerseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollectionSummaries(rows: List<UserCollectionSummaryEntity>)

    @Query("DELETE FROM user_saved_verse WHERE ownerKey = :ownerKey")
    suspend fun deleteSavedVersesForOwner(ownerKey: String)

    @Query("DELETE FROM user_collection_summary WHERE ownerKey = :ownerKey")
    suspend fun deleteCollectionSummariesForOwner(ownerKey: String)

    @Query("DELETE FROM user_saved_content_meta WHERE ownerKey = :ownerKey")
    suspend fun deleteMetaForOwner(ownerKey: String)

    @Query("DELETE FROM user_saved_verse WHERE ownerKey = :ownerKey AND verseId = :verseId")
    suspend fun deleteSavedVerse(ownerKey: String, verseId: String)

    @Query("DELETE FROM user_collection_summary WHERE ownerKey = :ownerKey AND collectionId = :collectionId")
    suspend fun deleteCollectionSummary(ownerKey: String, collectionId: String)

    @Transaction
    suspend fun replaceAllForOwner(
        ownerKey: String,
        verses: List<UserSavedVerseEntity>,
        collections: List<UserCollectionSummaryEntity>,
        meta: UserSavedContentMetaEntity,
    ) {
        deleteSavedVersesForOwner(ownerKey)
        deleteCollectionSummariesForOwner(ownerKey)
        if (verses.isNotEmpty()) insertSavedVerses(verses)
        if (collections.isNotEmpty()) insertCollectionSummaries(collections)
        insertMeta(meta)
    }
}
