package com.shelfspot.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.shelfspot.data.dao.ProductDao
import com.shelfspot.data.dao.ReferenceFeaturesDao
import com.shelfspot.data.dao.ReferenceImageDao
import com.shelfspot.data.entity.Product
import com.shelfspot.data.entity.ReferenceFeatures
import com.shelfspot.data.entity.ReferenceImage

@Database(
    entities = [Product::class, ReferenceImage::class, ReferenceFeatures::class],
    version = 1
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun referenceImageDao(): ReferenceImageDao
    abstract fun referenceFeaturesDao(): ReferenceFeaturesDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "shelfspot_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
