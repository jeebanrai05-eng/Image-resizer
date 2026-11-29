package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_projects")
data class RecentProjectEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val fileName: String,
  val operationType: String,
  val originalDimensions: String,
  val outputDimensions: String,
  val originalBytes: Long,
  val outputBytes: Long,
  val outputFormat: String,
  val savedUriString: String?,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_presets")
data class CustomPresetEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val platform: String,
  val width: Int,
  val height: Int,
  val createdAt: Long = System.currentTimeMillis(),
)
