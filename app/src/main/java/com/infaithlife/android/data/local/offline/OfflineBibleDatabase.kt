package com.infaithlife.android.data.local.offline

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Device-persistent Bible downloads (text). Rows are scoped by [OfflineBibleBundleEntity.ownerKey].
 * **Not** cleared on user logout (separate file from [com.infaithlife.android.data.local.db.InFaithDatabase]).
 */
@Database(
    entities = [
        OfflineBibleBundleEntity::class,
        OfflineBibleBookEntity::class,
        OfflineBibleChapterEntity::class,
        OfflineBibleAudioEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(OfflineBibleConverters::class)
abstract class OfflineBibleDatabase : RoomDatabase() {
    abstract fun offlineBibleDao(): OfflineBibleDao
}
