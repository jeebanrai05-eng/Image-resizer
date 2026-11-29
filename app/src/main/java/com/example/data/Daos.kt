package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentProjectDao {
  @Query("SELECT * FROM recent_projects ORDER BY timestamp DESC LIMIT 25")
  fun observeRecent(): Flow<List<RecentProjectEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(project: RecentProjectEntity)

  @Query("DELETE FROM recent_projects")
  suspend fun clearAll()
}

@Dao
interface CustomPresetDao {
  @Query("SELECT * FROM custom_presets ORDER BY createdAt DESC")
  fun observePresets(): Flow<List<CustomPresetEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(preset: CustomPresetEntity)

  @Query("DELETE FROM custom_presets WHERE id = :id")
  suspend fun deleteById(id: Long)
}
