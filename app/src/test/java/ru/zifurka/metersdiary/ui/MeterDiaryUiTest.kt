package ru.zifurka.metersdiary.ui

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.zifurka.metersdiary.data.local.AppDatabase
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.remote.ElectricityPriceDto
import ru.zifurka.metersdiary.data.remote.ElectricityPricesResponse
import ru.zifurka.metersdiary.data.remote.RegionDto
import ru.zifurka.metersdiary.data.remote.TariffRemoteDataSource
import ru.zifurka.metersdiary.data.repository.MeterRepository
import ru.zifurka.metersdiary.data.settings.SettingsRepository
import ru.zifurka.metersdiary.notifications.NotificationHelper
import ru.zifurka.metersdiary.ui.theme.MeterDiaryTheme
import ru.zifurka.metersdiary.util.Formatters

/** Управляемый источник сетевых тарифов для UI-тестов. */
private class FakeNetworkSource : TariffRemoteDataSource {
    var fail: Boolean = false
    var regionsCalls: Int = 0

    override suspend fun getRegions(): List<RegionDto> {
        regionsCalls++
        return listOf(
            RegionDto(id = 50, name = "Московская область", slug = "moskovskaya-oblast"),
            RegionDto(id = 77, name = "г. Москва", slug = "g-moskva"),
        )
    }

    override suspend fun getElectricityPrices(regionId: Int, year: Int): ElectricityPricesResponse {
        if (fail) error("Сеть недоступна")
        val region = if (regionId == 77) {
            RegionDto(id = 77, name = "г. Москва", slug = "g-moskva")
        } else {
            RegionDto(id = 50, name = "Московская область", slug = "moskovskaya-oblast")
        }
        return ElectricityPricesResponse(
            year = year,
            region = region,
            vatIncluded = false,
            items = listOf(
                ElectricityPriceDto(
                    id = "ep:$regionId:$year-10:1",
                    month = "$year-10",
                    supplier = "АО \"Мосэнергосбыт\"",
                    priceZone = "price",
                    energyRubPerMwh = 2500.0,
                    capacityRubPerMwMonth = 1_000_000.0,
                ),
                ElectricityPriceDto(
                    id = "ep:$regionId:$year-11:1",
                    month = "$year-11",
                    supplier = "АО \"Мосэнергосбыт\"",
                    priceZone = "price",
                    energyRubPerMwh = 2583.83,
                    capacityRubPerMwMonth = 1_320_904.86,
                ),
            ),
        )
    }
}

/**
 * Интеграционные UI-тесты на JVM (Robolectric + Compose Test + in-memory Room).
 * Проверяют навигацию, CRUD через интерфейс, сетевые состояния и уведомления.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class MeterDiaryUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var application: Application
    private lateinit var database: AppDatabase
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var viewModel: MetersViewModel
    private lateinit var network: FakeNetworkSource

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        application.getSharedPreferences("user_settings", Context.MODE_PRIVATE).edit().clear().commit()
        application.getSharedPreferences("reading_reminder_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        network = FakeNetworkSource()
        viewModelStore = ViewModelStore()
    }

    @After
    fun tearDown() {
        // Сначала отменяем корутины ViewModel, затем закрываем базу данных.
        viewModelStore.clear()
        database.close()
    }

    private fun launchApp() {
        val repository = MeterRepository(application, database)
        val settingsRepository = SettingsRepository(application)
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                MetersViewModel(application, repository, settingsRepository, network) as T
        }
        viewModel = ViewModelProvider(viewModelStore, factory)[MetersViewModel::class.java]
        composeRule.setContent {
            MeterDiaryTheme {
                MeterDiaryApp(viewModel = viewModel)
            }
        }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = 7_000) {
            composeRule.onAllNodesWithText(text, substring = substring)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForContentDescription(description: String) {
        composeRule.waitUntil(timeoutMillis = 7_000) {
            composeRule.onAllNodesWithContentDescription(description)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitUntilGone(text: String) {
        composeRule.waitUntil(timeoutMillis = 7_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
        }
    }

    /** Ждёт условие, попутно прокачивая главный looper через waitForIdle. */
    private fun waitForCondition(condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis = 7_000) {
            composeRule.waitForIdle()
            condition()
        }
    }

    /** Прокручивает LazyColumn на экране «Тарифы» до нужного элемента. */
    private fun scrollTariffsTo(text: String) {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
    }

    @Test
    fun bottomNavigationSettingsAndDatabaseBrowserOpen() {
        launchApp()
        waitForText("Добавить счётчик")

        // Экран настроек и сохранение выбранной темы в SharedPreferences.
        composeRule.onNodeWithText("Настройки").performClick()
        waitForText("Оформление")
        composeRule.onNodeWithText("Тёмная").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            application.getSharedPreferences("user_settings", Context.MODE_PRIVATE)
                .getString("theme_mode", null) == "DARK"
        }
        composeRule.onNodeWithText("Тарифы").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Квитанции").performScrollTo().assertIsDisplayed()

        // Экран со списком всех записей в RecyclerView.
        composeRule.onNodeWithText("Все данные (RecyclerView)").performScrollTo().performClick()
        waitForText("Все данные")
        composeRule.onNodeWithText("RecyclerView · счётчики, показания, тарифы, квитанции")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Счётчики: 0").assertIsDisplayed()
        composeRule.onNodeWithText("Показания").performClick()
        waitForText("Показания: 0")
        composeRule.onNodeWithContentDescription("Назад").performClick()

        // Возврат к вкладкам нижней навигации.
        waitForText("Оформление")
        composeRule.onNodeWithText("История").performClick()
        waitForText("История пока пуста")
        composeRule.onNodeWithText("Счётчики").performClick()
        waitForText("Добавить счётчик")
    }

    @Test
    fun fullCycleAddTariffAddMeterEnterReadingAndOpenHistory() {
        launchApp()
        waitForText("Добавить счётчик")

        // 1. Добавляем тариф на холодную воду через раздел «Настройки → Тарифы».
        composeRule.onNodeWithText("Настройки").performClick()
        waitForText("Оформление")
        composeRule.onNodeWithText("Тарифы").performScrollTo().performClick()
        waitForText("Актуальные тарифы из сети")
        scrollTariffsTo("Тарифы не добавлены")
        composeRule.onNodeWithText("Добавить тариф").performClick()
        waitForText("Новый тариф")
        composeRule.onNodeWithText("Тариф за единицу, ₽").performTextInput("50")
        composeRule.onNodeWithText("Добавить тариф").performScrollTo().performClick()
        waitUntilGone("Новый тариф")
        val expectedTariffLine = "${Formatters.formatMoney(50.0)} за 1 м³"
        scrollTariffsTo(expectedTariffLine)
        waitForText(expectedTariffLine)
        composeRule.onNodeWithContentDescription("Назад").performClick()
        waitForText("Оформление")
        composeRule.onNodeWithText("Счётчики").performClick()
        waitForText("Добавить счётчик")

        // 2. Добавляем счётчик (по умолчанию: вода, холодная, м³, начальное 0).
        composeRule.onNodeWithText("Добавить счётчик").performClick()
        waitForText("Новый счётчик")
        // Форма счётчика содержит поле прикрепления фото (камера или выбор фото).
        composeRule.onNodeWithText("Фото счётчика").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Выбрать фото").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Сделать фото").assertIsDisplayed()
        composeRule.onNodeWithText("Добавить счётчик").performScrollTo().performClick()
        waitForText("Мои счётчики")
        waitForText("Холодная вода")
        composeRule.onNodeWithText("Показания не внесены").assertIsDisplayed()
        composeRule.onNodeWithText("Ждёт показаний").assertIsDisplayed()
        composeRule.onAllNodesWithText(Formatters.formatMoney(0.0))[0].assertIsDisplayed()

        // 3. Вносим показание: отрицательное значение отклоняется, 10 м³ принимается.
        composeRule.onNodeWithContentDescription("Внести показание").performClick()
        waitForText("Новое показание")
        // В форме показания есть прикрепление фото показаний (лабораторная работа №4).
        composeRule.onNodeWithText("Фото показаний").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Выбрать фото").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Сделать фото").assertIsDisplayed()
        composeRule.onNodeWithText("Показание").performScrollTo().performTextInput("-5")
        composeRule.onNodeWithText("Сохранить показание").performScrollTo().performClick()
        waitForText("Показание не может быть меньше предыдущего: 0 м³")

        composeRule.onNodeWithText("Показание").performTextReplacement("10")
        composeRule.onNodeWithText("Сохранить показание").performScrollTo().performClick()
        waitForText("Мои счётчики")
        waitForText("Все показания внесены")
        waitForText("10 м³")
        val fiveHundred = Formatters.formatMoney(500.0)
        waitForText(fiveHundred)
        composeRule.onAllNodesWithText(fiveHundred)[0].assertIsDisplayed()

        // 4. История показывает анимированный график, показание и рассчитанную стоимость.
        composeRule.onNodeWithText("История").performClick()
        waitForText("История показаний")
        waitForText("График изменения показаний")
        waitForText("Холодная вода · м³")
        waitForText("Всего за всё время")
        waitForText("1 показание")
        composeRule.onAllNodesWithText(fiveHundred)[0].assertIsDisplayed()
    }

    @Test
    fun demoDataSummaryHistoryAndDatabaseBrowser() {
        launchApp()
        waitForText("Добавить счётчик")

        composeRule.onNodeWithText("Посмотреть на демо-данных").performClick()
        val total = Formatters.formatMoney(2550.19)
        waitForText("Мои счётчики")
        waitForText(total)
        composeRule.onNodeWithText(total).assertIsDisplayed()
        waitForText("Внесено 2 из 3 показаний")

        composeRule.onNodeWithText("Холодная вода").assertIsDisplayed()
        composeRule.onNodeWithText("Горячая вода").assertIsDisplayed()
        composeRule.onNodeWithText("Электроэнергия").assertIsDisplayed()
        waitForText("Ждёт показаний")
        composeRule.onNodeWithText("Ждёт показаний").assertIsDisplayed()
        composeRule.onAllNodesWithText("Внесено")[0].assertIsDisplayed()
        composeRule.onNodeWithText(Formatters.formatMoney(434.72)).assertIsDisplayed()
        composeRule.onNodeWithText(Formatters.formatMoney(2115.47)).assertIsDisplayed()

        // История по всем счётчикам: анимированный график и сводка.
        composeRule.onNodeWithText("История").performClick()
        waitForText("История показаний")
        waitForText("График изменения показаний")
        waitForText("Горячая вода · м³")
        waitForText("Всего за всё время")
        waitForText("14 показаний")
        composeRule.onNodeWithText("14 показаний").assertIsDisplayed()

        // Просмотр всех таблиц через RecyclerView-экран.
        composeRule.onNodeWithText("Настройки").performClick()
        waitForText("Оформление")
        composeRule.onNodeWithText("Все данные (RecyclerView)").performScrollTo().performClick()
        waitForText("Все данные")
        waitForText("Счётчики: 3")
        composeRule.onNodeWithText("Показания").performClick()
        waitForText("Показания: 14")
        composeRule.onNodeWithText("Тарифы").performClick()
        waitForText("Тарифы: 4")
        composeRule.onNodeWithText("Квитанции").performClick()
        waitForText("Квитанции: 3")
        composeRule.onNodeWithContentDescription("Назад").performClick()
        waitForText("Оформление")
        composeRule.onNodeWithText("Счётчики").performClick()
        waitForText("Мои счётчики")
    }

    @Test
    fun editTariffAndDeleteReadingRecalculateSummary() {
        launchApp()
        waitForText("Добавить счётчик")
        composeRule.onNodeWithText("Посмотреть на демо-данных").performClick()
        waitForText("Мои счётчики")
        waitForText("Холодная вода")

        // Меняем тариф холодной воды через «Настройки → Тарифы»: 57,20 → 100,00 ₽.
        composeRule.onNodeWithText("Настройки").performClick()
        waitForText("Оформление")
        composeRule.onNodeWithText("Тарифы").performScrollTo().performClick()
        scrollTariffsTo("Вода · Холодная")
        waitForText("Вода · Холодная")
        composeRule.onNodeWithText("Вода · Холодная").performClick()
        waitForText("Редактировать тариф")
        composeRule.onNodeWithText("57,2").assertIsDisplayed()
        composeRule.onNodeWithText("57,2").performTextReplacement("100")
        composeRule.onNodeWithText("Сохранить изменения").performScrollTo().performClick()
        // Ждём завершения сохранения в Room и возврата на список тарифов.
        waitForCondition {
            viewModel.uiState.value.tariffs.any { tariff ->
                tariff.category == MeterCategory.WATER &&
                    tariff.subtype == ru.zifurka.metersdiary.data.model.WaterSubtype.COLD &&
                    kotlin.math.abs(tariff.rate - 100.0) < 1e-9
            }
        }
        waitUntilGone("Редактировать тариф")
        scrollTariffsTo("Вода · Холодная")
        waitForText("Вода · Холодная")
        composeRule.onNodeWithContentDescription("Назад").performClick()
        waitForText("Оформление")
        composeRule.onNodeWithText("Счётчики").performClick()
        waitForText("Мои счётчики")

        // Открываем холодную воду: 7,6 м³ × 100 = 760,00 ₽.
        composeRule.onNodeWithText("Холодная вода").performClick()
        waitForText("Показания по месяцам")
        waitForText(Formatters.formatMoney(760.0))

        // Удаляем последнее (текущее) показание холодной воды.
        waitForContentDescription("Удалить показание")
        composeRule.onAllNodesWithContentDescription("Удалить показание")[0].performClick()
        waitForText("Удалить показание?")
        composeRule.onNodeWithText("Удалить").performClick()
        composeRule.waitUntil(timeoutMillis = 7_000) {
            composeRule.onAllNodesWithContentDescription("Удалить показание")
                .fetchSemanticsNodes().size == 4
        }

        // На главном экране остаётся только расчёт по электроэнергии: 2 115,47 ₽.
        composeRule.onNodeWithContentDescription("Назад").performClick()
        waitForText("Мои счётчики")
        waitForText("Внесено 1 из 3 показаний")
        waitForText(Formatters.formatMoney(2115.47))
        composeRule.onAllNodesWithText(Formatters.formatMoney(2115.47))[0].assertIsDisplayed()
    }

    @Test
    fun networkTariffsErrorRetryAndImportToLocalTariffs() {
        network.fail = true
        launchApp()
        waitForText("Добавить счётчик")

        composeRule.onNodeWithText("Настройки").performClick()
        waitForText("Оформление")
        composeRule.onNodeWithText("Тарифы").performScrollTo().performClick()

        // Состояние ошибки и повторная загрузка.
        waitForText("Актуальные тарифы из сети")
        waitForText("Не удалось загрузить тарифы")
        composeRule.onNodeWithText("Не удалось загрузить тарифы").assertIsDisplayed()
        network.fail = false
        composeRule.onNodeWithText("Повторить").performClick()

        // Состояние успешной загрузки: показывается последний месяц и цена за кВт·ч.
        waitForText("АО \"Мосэнергосбыт\"")
        val networkPrice = "${Formatters.formatMoney(2583.83 / 1000.0)}/кВт·ч"
        val localLine = "${Formatters.formatMoney(2583.83 / 1000.0)} за 1 кВт·ч"
        waitForText(networkPrice)
        composeRule.onNodeWithText(networkPrice).assertIsDisplayed()
        assertTrue(network.regionsCalls >= 1)

        // Добавляем сетевую цену в локальные тарифы.
        scrollTariffsTo("В тарифы")
        composeRule.onAllNodesWithText("В тарифы")[0].performSemanticsAction(SemanticsActions.OnClick)
        waitForCondition {
            viewModel.uiState.value.tariffs.any { it.category == MeterCategory.ELECTRICITY }
        }
        scrollTariffsTo(localLine)
        waitForText(localLine)
        composeRule.onNodeWithText(localLine).assertIsDisplayed()
    }

    @Test
    fun notificationChannelTestReminderAndReminderDaySetting() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val notificationManager = application.getSystemService(NotificationManager::class.java)
        assertNotNull(notificationManager.getNotificationChannel(NotificationHelper.CHANNEL_ID))

        launchApp()
        waitForText("Добавить счётчик")
        composeRule.onNodeWithText("Настройки").performClick()
        waitForText("Оформление")

        composeRule.onNodeWithText("Проверить уведомление").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 7_000) {
            shadowOf(notificationManager).allNotifications.isNotEmpty()
        }
        assertTrue(shadowOf(notificationManager).allNotifications.isNotEmpty())

        composeRule.onNodeWithContentDescription("Следующий день").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            application.getSharedPreferences("user_settings", Context.MODE_PRIVATE)
                .getInt("reminder_day", 0) == 26
        }
        waitForText("Каждый месяц, 26-е число")
    }
}
