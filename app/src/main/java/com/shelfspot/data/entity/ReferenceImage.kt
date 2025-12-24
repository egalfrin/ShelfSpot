package com.shelfspot.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = Product::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ReferenceImage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val filePath: String,
    val width: Int,
    val height: Int,
    val createdAt: Long
)
