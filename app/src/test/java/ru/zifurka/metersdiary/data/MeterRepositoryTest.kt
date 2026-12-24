package ru.zifurka.metersdiary.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import ru.zifurka.metersdiary.data.local.AppDatabase
import ru.zifurka.metersdiary.data.local.entity.Bill
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.local.entity.Tariff
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.model.WaterSubtype
import ru.zifurka.metersdiary.data.repository.MeterRepository
import ru.zifurka.metersdiary.data.settings.SettingsRepository
import ru.zifurka.metersdiary.data.settings.ThemeMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * Проверка Room-слоя и SharedPreferences на реальной SQLite (через Robolectric):
 * CRUD для всех сущностей, пересчёт расхода и каскадное удаление.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MeterRepositoryTest {

    private lateinit var application: Application
    private lateinit var database: AppDatabase
    private lateinit var repository: MeterRepository
    private lateinit var settings: SettingsRepository

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        application.getSharedPreferences("user_settings", Context.MODE_PRIVATE).edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = MeterRepository(application, database)
        settings = SettingsRepository(application)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun meter(
        id: String = "m1",
        name: String = "Холодная вода",
        initial: Double = 100.0,
    ) = Meter(
        id = id,
        name = name,
        category = MeterCategory.WATER,
        subtype = WaterSubtype.COLD,
        serialNumber = "СВ-0001",
        unit = "м³",
        initialReading = initial,
        installationDate = LocalDate.of(2024, 5, 1),
        verificationDate = LocalDate.of(2028, 5, 1),
        location = "Ванная",
    )

    @Test
    fun meterCrudWorks() = runBlocking {
        val cold = meter()
        repository.addMeter(cold)
        assertEquals(listOf(cold), repository.meters.first())

        val updated = cold.copy(name = "Вода в ванной", initialReading = 105.0)
        repository.updateMeter(updated)
        assertEquals("Вода в ванной", repository.meters.first().single().name)
        assertEquals(105.0, repository.meters.first().single().initialReading, 1e-9)

        repository.deleteMeter(cold.id)
        assertTrue(repository.meters.first().isEmpty())
    }

    @Test
    fun readingCrudRecalculatesConsumptionInChronologicalOrder() = runBlocking {
        repository.addMeter(meter(initial = 100.0))

        repository.addReading(
            Reading(meterId = "m1", date = LocalDate.of(2026, 2, 10), value = 130.0),
        )
        repository.addReading(
            Reading(meterId = "m1", date = LocalDate.of(2026, 1, 10), value = 110.0),
        )
        repository.addReading(
            Reading(meterId = "m1", date = LocalDate.of(2026, 1, 5), value = 105.0),
        )

        var stored = database.readingDao().getForMeter("m1")
        assertEquals(listOf(105.0, 110.0, 130.0), stored.map { it.value })
        assertEquals(listOf(5.0, 5.0, 20.0), stored.map { it.consumption })

        // Исправляем январское показание: расход пересчитывается для него и для следующего.
        val second = stored[1]
        repository.updateReading(second.copy(value = 112.0, confirmed = true))
        stored = database.readingDao().getForMeter("m1")
        assertEquals(listOf(5.0, 7.0, 18.0), stored.map { it.consumption })
        assertTrue(database.readingDao().getById(second.id)!!.confirmed)

        // Удаление промежуточного показания пересчитывает расход следующего от предыдущего.
        repository.deleteReading(stored[1])
        stored = database.readingDao().getForMeter("m1")
        assertEquals(listOf(105.0, 130.0), stored.map { it.value })
        assertEquals(listOf(5.0, 25.0), stored.map { it.consumption })

        // После изменения начального показания расходы также пересчитываются.
        repository.updateMeter(repository.meters.first().single().copy(initialReading = 100.0))
        stored = database.readingDao().getForMeter("m1")
        assertEquals(listOf(5.0, 25.0), stored.map { it.consumption })
    }

    @Test
    fun deletingMeterCascadesReadings() = runBlocking {
        repository.addMeter(meter())
        repository.addReading(
            Reading(meterId = "m1", date = LocalDate.of(2026, 1, 10), value = 110.0),
        )
        assertEquals(1, repository.readingsWithMeter.first().size)

        repository.deleteMeter("m1")

        assertTrue(repository.readingsWithMeter.first().isEmpty())
    }

    @Test
    fun tariffCrudWorks() = runBlocking {
        val tariff = Tariff(
            category = MeterCategory.WATER,
            subtype = WaterSubtype.COLD,
            rate = 57.20,
            startDate = LocalDate.of(2026, 1, 1),
        )
        repository.addTariff(tariff)
        var stored = repository.tariffs.first().single()
        assertTrue(stored.id > 0)
        assertEquals(57.20, stored.rate, 1e-9)
        assertEquals(WaterSubtype.COLD, stored.subtype)

        repository.updateTariff(stored.copy(rate = 60.0, endDate = LocalDate.of(2026, 12, 31)))
        stored = repository.tariffs.first().single()
        assertEquals(60.0, stored.rate, 1e-9)
        assertEquals(LocalDate.of(2026, 12, 31), stored.endDate)

        repository.deleteTariff(stored)
        assertTrue(repository.tariffs.first().isEmpty())
    }

    @Test
    fun billCrudWorks() = runBlocking {
        repository.addBill(Bill(period = YearMonth.of(2026, 12), totalAmount = 2550.19, paid = false))
        var stored = repository.bills.first().single()
        assertTrue(stored.id > 0)
        assertFalse(stored.paid)
        assertEquals(YearMonth.of(2026, 12), stored.period)

        repository.updateBill(stored.copy(paid = true))
        stored = repository.bills.first().single()
        assertTrue(stored.paid)

        repository.deleteBill(stored)
        assertTrue(repository.bills.first().isEmpty())
    }

    @Test
    fun demoDataLoadsAndClearsAllTables() = runBlocking {
        repository.loadDemoData()

        val meters = repository.meters.first()
        val readings = repository.readingsWithMeter.first()
        val tariffs = repository.tariffs.first()
        val bills = repository.bills.first()

        assertEquals(3, meters.size)
        assertEquals(14, readings.size)
        assertEquals(4, tariffs.size)
        assertEquals(3, bills.size)
        assertTrue(bills.any { it.paid })
        assertTrue(bills.any { !it.paid })
        assertNotNull(readings.firstOrNull { it.meter.subtype == WaterSubtype.HOT })

        repository.clearAllData()
        assertTrue(repository.meters.first().isEmpty())
        assertTrue(repository.readingsWithMeter.first().isEmpty())
        assertTrue(repository.tariffs.first().isEmpty())
        assertTrue(repository.bills.first().isEmpty())
    }

    @Test
    fun settingsPersistInSharedPreferences() {
        assertEquals(ThemeMode.SYSTEM, settings.settings.value.themeMode)
        assertEquals(25, settings.settings.value.reminderDay)

        settings.setThemeMode(ThemeMode.DARK)
        settings.setNotificationsEnabled(false)
        settings.setReminderDay(31)
        settings.setRegionId(77)

        // Новый экземпляр репозитория читает сохранённые значения из SharedPreferences.
        val restored = SettingsRepository(application).settings.value
        assertEquals(ThemeMode.DARK, restored.themeMode)
        assertFalse(restored.notificationsEnabled)
        assertEquals(28, restored.reminderDay)
        assertEquals(77, restored.regionId)
    }
}
