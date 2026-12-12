package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.dao.AlertDao
import com.example.data.dao.EmergencyContactDao
import com.example.data.dao.OfflineMapRegionDao
import com.example.data.dao.SensorReadingDao
import com.example.data.dao.SmsDispatchLogDao
import com.example.data.dao.SyncQueueDao
import com.example.data.local.AlertEntity
import com.example.data.local.EmergencyContactEntity
import com.example.data.local.OfflineMapRegionEntity
import com.example.data.local.SensorReadingEntity
import com.example.data.local.SmsDispatchLogEntity
import com.example.data.local.SyncQueueEntity

@Database(
    entities = [
        AlertEntity::class,
        EmergencyContactEntity::class,
        OfflineMapRegionEntity::class,
        SmsDispatchLogEntity::class,
        SyncQueueEntity::class,
        SensorReadingEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SahaayDatabase : RoomDatabase() {
    abstract fun alertDao(): AlertDao
    abstract fun emergencyContactDao(): EmergencyContactDao
    abstract fun offlineMapRegionDao(): OfflineMapRegionDao
    abstract fun smsDispatchLogDao(): SmsDispatchLogDao
    abstract fun syncQueueDao(): SyncQueueDao
    abstract fun sensorReadingDao(): SensorReadingDao

    companion object {
        @Volatile
        private var INSTANCE: SahaayDatabase? = null

        fun getInstance(context: Context): SahaayDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SahaayDatabase::class.java,
                    "sahaay_offline.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
