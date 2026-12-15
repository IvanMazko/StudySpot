package com.example.studyspot.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.studyspot.data.local.dao.BookingDao
import com.example.studyspot.data.local.dao.SeatDao
import com.example.studyspot.data.local.dao.TimeSlotDao
import com.example.studyspot.data.local.entity.BookingEntity
import com.example.studyspot.data.local.entity.SeatEntity
import com.example.studyspot.data.local.entity.TimeSlotEntity

@Database(
    entities = [SeatEntity::class, TimeSlotEntity::class, BookingEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class StudySpotDatabase : RoomDatabase() {

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // The v1 seeded hall inserted 275 bookings before users could create their own.
                // Older v1 databases could have been created without this batch.
                val hasSeedBatch = db.query(
                    """
                    SELECT 1 FROM bookings AS first_seed
                    JOIN bookings AS last_seed ON last_seed.id = 275
                    WHERE first_seed.id = 1
                      AND first_seed.seatId = 'seat-2' AND first_seed.timeSlotId = 'morning'
                      AND last_seed.seatId = 'seat-56' AND last_seed.timeSlotId = 'evening'
                      AND last_seed.date = date(first_seed.date, '+3 days')
                      AND (SELECT COUNT(*) FROM bookings WHERE id BETWEEN 1 AND 275) = 275
                    """.trimIndent(),
                ).use { it.moveToFirst() }

                if (hasSeedBatch) {
                    db.execSQL(
                        "UPDATE bookings SET userId = 'demo-occupancy' " +
                            "WHERE id BETWEEN 1 AND 275 AND userId = 'demo-user'",
                    )
                }
            }
        }
    }

    abstract fun seatDao(): SeatDao

    abstract fun timeSlotDao(): TimeSlotDao

    abstract fun bookingDao(): BookingDao
}
