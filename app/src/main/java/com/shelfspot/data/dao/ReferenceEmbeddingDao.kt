package com.shelfspot.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.shelfspot.data.entity.ReferenceEmbedding

@Dao
interface ReferenceEmbeddingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(embedding: ReferenceEmbedding)

    @Query("SELECT * FROM referenceembedding WHERE referenceImageId = :referenceImageId")
    suspend fun getEmbeddingForImage(referenceImageId: Long): ReferenceEmbedding?

    @Query("DELETE FROM referenceembedding WHERE referenceImageId = :referenceImageId")
    suspend fun delete(referenceImageId: Long)
    
    @Query("SELECT * FROM referenceembedding")
    suspend fun getAllEmbeddings(): List<ReferenceEmbedding>
}
