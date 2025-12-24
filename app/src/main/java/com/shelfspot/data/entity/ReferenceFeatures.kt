package com.shelfspot.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = ReferenceImage::class,
            parentColumns = ["id"],
            childColumns = ["referenceImageId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ReferenceFeatures(
    @PrimaryKey val referenceImageId: Long,
    val kpFilePath: String,
    val descFilePath: String,
    val extractorVersion: Int
)
