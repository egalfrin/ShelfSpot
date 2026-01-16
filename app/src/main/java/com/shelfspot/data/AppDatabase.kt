package com.shelfspot.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.shelfspot.data.dao.ProductDao
import com.shelfspot.data.dao.ReferenceEmbeddingDao
import com.shelfspot.data.dao.ReferenceImageDao
import com.shelfspot.data.entity.Converters
import com.shelfspot.data.entity.Product
import com.shelfspot.data.entity.ReferenceEmbedding
import com.shelfspot.data.entity.ReferenceImage

@Database(
    entities = [Product::class, ReferenceImage::class, ReferenceEmbedding::class],
    version = 2
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun referenceImageDao(): ReferenceImageDao
    abstract fun referenceEmbeddingDao(): ReferenceEmbeddingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "shelfspot_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
