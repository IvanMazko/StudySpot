package com.example.studyspot.data.repository

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyspot.data.local.DatabaseSeeder
import com.example.studyspot.data.local.StudySpotDatabase
import com.example.studyspot.domain.repository.BookingConflictException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineBookingRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val clock = Clock.fixed(Instant.parse("2026-11-28T09:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.now(clock)
    // The demo seeder only creates bookings for today and the next three days.
    private val bookingDate = today.plusDays(4)
    private val seatId = "seat-1"
    private val timeSlotId = "morning"
    private lateinit var database: StudySpotDatabase
    private lateinit var repository: OfflineBookingRepository

    @Before
    fun setUp() = runTest {
        database = Room.inMemoryDatabaseBuilder(context, StudySpotDatabase::class.java).build()
        DatabaseSeeder(database, clock).seed()
        repository = OfflineBookingRepository(database, clock)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun createdBookingSurvivesReopeningDatabase() = runTest {
        val name = "offline-bookings-${UUID.randomUUID()}.db"
        try {
            val db = Room.databaseBuilder(context, StudySpotDatabase::class.java, name).build()
            val saved = try {
                DatabaseSeeder(db, clock).seed()
                OfflineBookingRepository(db, clock).createBooking(seatId, bookingDate, timeSlotId)

                db.bookingDao().getForTimeSlot(bookingDate, timeSlotId).single().also { booking ->
                    assertTrue(booking.id > 0)
                    assertEquals(seatId, booking.seatId)
                    assertEquals(bookingDate, booking.date)
                    assertEquals(timeSlotId, booking.timeSlotId)
                    assertEquals("demo-user", booking.userId)
                }
            } finally {
                db.close()
            }

            val reopened = Room.databaseBuilder(context, StudySpotDatabase::class.java, name).build()
            try {
                assertEquals(saved, reopened.bookingDao().getById(saved.id))
                assertEquals(saved.id, OfflineBookingRepository(reopened, clock).observeMyBookings().first().single().id)
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun migratingSeededDatabaseKeepsOnlyPersonalBookingInMyBookings() = runTest {
        val name = "old-offline-bookings-${UUID.randomUUID()}.db"
        try {
            val oldDb = Room.databaseBuilder(context, StudySpotDatabase::class.java, name).build()
            try {
                DatabaseSeeder(oldDb, clock).seed()
                OfflineBookingRepository(oldDb, clock).createBooking(seatId, bookingDate, timeSlotId)
                val sqlite = oldDb.openHelper.writableDatabase
                sqlite.execSQL("UPDATE bookings SET userId = 'demo-user'")
                sqlite.version = 1
            } finally {
                oldDb.close()
            }

            val reopened = Room.databaseBuilder(context, StudySpotDatabase::class.java, name)
                .addMigrations(StudySpotDatabase.MIGRATION_1_2)
                .build()
            try {
                val bookings = OfflineBookingRepository(reopened, clock).observeMyBookings().first()
                assertEquals(276L, bookings.single().id)
                assertEquals(12, reopened.bookingDao().getForTimeSlot(today, timeSlotId).size)
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun occupiedSeatThrowsConflictAndPreservesOriginalBooking() = runTest {
        repository.createBooking(seatId, bookingDate, timeSlotId)
        val original = database.bookingDao().getForTimeSlot(bookingDate, timeSlotId).single()

        try {
            repository.createBooking(seatId, bookingDate, timeSlotId)
            fail("Expected a booking conflict")
        } catch (_: BookingConflictException) {
            assertEquals(listOf(original), database.bookingDao().getForTimeSlot(bookingDate, timeSlotId))
        }
    }

    @Test
    fun startedIntervalsAreRejectedWithoutSaving() = runTest {
        for (date in listOf(today.minusDays(1), today)) {
            try {
                repository.createBooking(seatId, date, timeSlotId)
                fail("Expected the interval on $date to be rejected")
            } catch (_: IllegalArgumentException) {
                val bookings = database.bookingDao().getForTimeSlot(date, timeSlotId)
                assertFalse(bookings.any { it.seatId == seatId })
            }
        }
    }

    @Test
    fun cancellationFreesSeatAndReturnsFalseWhenAlreadyRemoved() = runTest {
        repository.createBooking(seatId, bookingDate, timeSlotId)
        val original = database.bookingDao().getForTimeSlot(bookingDate, timeSlotId).single()

        assertTrue(repository.cancelBooking(original.id))
        assertNull(database.bookingDao().getById(original.id))
        assertFalse(repository.cancelBooking(original.id))

        repository.createBooking(seatId, bookingDate, timeSlotId)
        val replacement = database.bookingDao().getForTimeSlot(bookingDate, timeSlotId).single()
        assertEquals(seatId, replacement.seatId)
    }

    @Test
    fun concurrentRequestsCreateOnlyOneBooking() = runTest {
        val start = CompletableDeferred<Unit>()
        val requests = List(2) {
            async {
                start.await()
                try {
                    repository.createBooking(seatId, bookingDate, timeSlotId)
                    true
                } catch (_: BookingConflictException) {
                    false
                }
            }
        }

        start.complete(Unit)

        assertEquals(1, requests.awaitAll().count { it })
        val saved = database.bookingDao().getForTimeSlot(bookingDate, timeSlotId).single()
        assertEquals(seatId, saved.seatId)
    }
}
