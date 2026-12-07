package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TransactionEntity::class,
        StudentEntity::class,
        AssessmentEntity::class,
        AttendanceEntity::class,
        TuitionInvoiceEntity::class,
        AcademySettingsEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AcademyDatabase : RoomDatabase() {
    abstract fun academyDao(): AcademyDao

    companion object {
        @Volatile
        private var INSTANCE: AcademyDatabase? = null

        fun getInstance(context: Context): AcademyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AcademyDatabase::class.java,
                    "math_zone_academy.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
