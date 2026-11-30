package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ParkingDatabase
import com.example.data.repository.ParkingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: ParkingDatabase
    private lateinit var repository: ParkingRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, ParkingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ParkingRepository(context, database.parkingDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `read app name string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("내 차 위치", appName)
    }

    @Test
    fun `save update memo and finish parking session`() = runTest {
        val id = repository.saveNewParkingSpot(
            latitude = 37.56654,
            longitude = 126.97801,
            accuracyMeters = 6f,
            memo = "지하 2층 B구역",
            photoPath = null
        )

        val active = repository.activeSpot.first()
        assertNotNull(active)
        assertEquals(id, active?.id)
        assertEquals("지하 2층 B구역", active?.memo)
        assertEquals(37.56654, active?.latitude ?: 0.0, 0.00001)

        repository.updateMemo(id, "지하 2층 B-14 기둥")
        val updated = repository.activeSpot.first()
        assertEquals("지하 2층 B-14 기둥", updated?.memo)

        repository.finishParkingSession()
        val afterClear = repository.activeSpot.first()
        assertNull(afterClear)

        val history = repository.historySpots.first()
        assertEquals(1, history.size)
        assertEquals("지하 2층 B-14 기둥", history.first().memo)
    }
}
