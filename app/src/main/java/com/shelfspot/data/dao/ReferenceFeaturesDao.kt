package com.shelfspot.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.shelfspot.data.entity.ReferenceFeatures

@Dao
interface ReferenceFeaturesDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(features: ReferenceFeatures)

    @Query("SELECT * FROM referencefeatures WHERE referenceImageId = :referenceImageId")
    suspend fun getFeaturesForImage(referenceImageId: Long): ReferenceFeatures?

    @Query("DELETE FROM referencefeatures WHERE referenceImageId = :referenceImageId")
    suspend fun delete(referenceImageId: Long)
}
