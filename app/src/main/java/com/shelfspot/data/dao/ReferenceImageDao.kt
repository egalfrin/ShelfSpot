package com.shelfspot.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.shelfspot.data.entity.ReferenceImage

@Dao
interface ReferenceImageDao {
    @Query("SELECT * FROM referenceimage WHERE productId = :productId")
    suspend fun getImagesForProduct(productId: Long): List<ReferenceImage>

    @Insert
    suspend fun insert(image: ReferenceImage): Long

    @Update
    suspend fun update(image: ReferenceImage)

    @Query("DELETE FROM referenceimage WHERE id = :imageId")
    suspend fun delete(imageId: Long)
}
