package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.EmpireDatabase
import com.example.data.repository.EmpireRepository
import com.example.domain.model.AcademicCatalog
import com.example.domain.model.GameMode
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EmpirePersistenceRobolectricTest {

    private lateinit var db: EmpireDatabase
    private lateinit var repo: EmpireRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, EmpireDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = EmpireRepository(db.empireDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun resetProgress_purgesOnlyTargetSaveAndPreservesIndependentSaves() = runTest {
        val saveA = repo.createNewSave("Centro Alfa", 2026, GameMode.CAREER, AcademicCatalog.globalCities.first(), 1000L)
        val saveB = repo.createNewSave("Centro Beta", 2027, GameMode.SANDBOX, AcademicCatalog.globalCities[1], 2000L)

        assertNotNull(repo.getSave(saveA.id))
        assertNotNull(repo.getSave(saveB.id))
        assertTrue(repo.getStudents(saveA.id).isNotEmpty())
        assertTrue(repo.getAllBuildings(saveA.id).isNotEmpty())

        // Reset Save A completely
        repo.deleteSaveCompletely(saveA.id)

        // Verify Save A is completely purged across all tables
        assertNull(repo.getSave(saveA.id))
        assertTrue(repo.getStudents(saveA.id).isEmpty())
        assertTrue(repo.getStaff(saveA.id).isEmpty())
        assertTrue(repo.getAllBuildings(saveA.id).isEmpty())
        assertTrue(repo.getCampuses(saveA.id).isEmpty())
        assertTrue(repo.getEvents(saveA.id).isEmpty())
        assertTrue(repo.getResearch(saveA.id).isEmpty())

        // Verify independent Save B is untouched!
        assertNotNull(repo.getSave(saveB.id))
        assertTrue(repo.getStudents(saveB.id).isNotEmpty())
        assertTrue(repo.getAllBuildings(saveB.id).isNotEmpty())
    }
}
