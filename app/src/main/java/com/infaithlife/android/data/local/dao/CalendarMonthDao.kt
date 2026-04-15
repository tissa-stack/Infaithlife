package com.infaithlife.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.infaithlife.android.data.local.entity.CalendarMonthEntity

@Dao
interface CalendarMonthDao {

    @Query("SELECT * FROM calendar_months WHERE month = :month AND year = :year LIMIT 1")
    suspend fun get(month: Int, year: Int): CalendarMonthEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CalendarMonthEntity)
}
