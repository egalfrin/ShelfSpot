package com.shelfspot.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.nio.ByteBuffer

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
data class ReferenceEmbedding(
    @PrimaryKey val referenceImageId: Long,
    val embedding: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ReferenceEmbedding

        if (referenceImageId != other.referenceImageId) return false
        if (!embedding.contentEquals(other.embedding)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = referenceImageId.hashCode()
        result = 31 * result + embedding.contentHashCode()
        return result
    }
}

class Converters {
    @TypeConverter
    fun fromFloatArray(value: FloatArray?): ByteArray? {
        if (value == null) return null
        val buffer = ByteBuffer.allocate(value.size * 4)
        buffer.asFloatBuffer().put(value)
        return buffer.array()
    }

    @TypeConverter
    fun toFloatArray(value: ByteArray?): FloatArray? {
        if (value == null) return null
        val buffer = ByteBuffer.wrap(value)
        val floatArray = FloatArray(value.size / 4)
        buffer.asFloatBuffer().get(floatArray)
        return floatArray
    }
}
