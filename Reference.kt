package com.example.geurimjaryoham.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "references")
data class Reference(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val category: String = "미분류",
    val sourceUrl: String? = null,
    val addedAt: Long = System.currentTimeMillis()
)
