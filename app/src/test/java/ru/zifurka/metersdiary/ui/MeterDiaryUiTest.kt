package ru.zifurka.metersdiary.ui

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.zifurka.metersdiary.data.local.AppDatabase
import ru.zifurka.metersdiary.data.repository.MeterRepository
import ru.zifurka.metersdiary.data.settings.SettingsRepository
import ru.zifurka.metersdiary.ui.theme.MeterDiaryTheme
import ru.zifurka.metersdiary.util.Formatters

/**
 * Интеграционные UI-тесты на JVM (Robolectric + Compose Test + in-memory Room).
 * Проверяют навигацию, CRUD через интерфейс и локальное сохранение данных.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class MeterDiaryUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var application: Application
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        application.getSharedPreferences("user_settings", Context.MODE_PRIVATE).edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun launchApp() {
        val repository = MeterRepository(application, database)
        val settingsRepository = SettingsRepository(application)
        val viewModel = MetersViewModel(application, repository, settingsRepository)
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
        composeRule.onNodeWithText("Тарифы").assertIsDisplayed()
        composeRule.onNodeWithText("Квитанции").assertIsDisplayed()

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
        waitForText("Тарифы")
        composeRule.onNodeWithText("Тарифы").performClick()
        waitForText("Тарифы не добавлены")
        composeRule.onNodeWithText("Добавить тариф").performClick()
        waitForText("Новый тариф")
        composeRule.onNodeWithText("Тариф за единицу, ₽").performTextInput("50")
        composeRule.onNodeWithText("Добавить тариф").performScrollTo().performClick()
        waitForText("${Formatters.formatMoney(50.0)} за 1 м³")
        composeRule.onNodeWithContentDescription("Назад").performClick()
        waitForText("Оформление")
        composeRule.onNodeWithText("Счётчики").performClick()
        waitForText("Добавить счётчик")

        // 2. Добавляем счётчик Cold Water (по умолчанию: вода, холодная, м³, начальное 0).
        composeRule.onNodeWithText("Добавить счётчик").performClick()
        waitForText("Новый счётчик")
        composeRule.onNodeWithText("Добавить счётчик").performScrollTo().performClick()
        waitForText("Мои счётчики")
        waitForText("Холодная вода")
        composeRule.onNodeWithText("Показания не внесены").assertIsDisplayed()
        composeRule.onNodeWithText("Ждёт показаний").assertIsDisplayed()
        composeRule.onAllNodesWithText(Formatters.formatMoney(0.0))[0].assertIsDisplayed()

        // 3. Вносим показание: отрицательное значение отклоняется, 10 м³ принимается.
        composeRule.onNodeWithContentDescription("Внести показание").performClick()
        waitForText("Новое показание")
        composeRule.onNodeWithText("Показание").performTextInput("-5")
        composeRule.onNodeWithText("Сохранить показание").performScrollTo().performClick()
        waitForText("Показание не может быть меньше предыдущего: 0 м³")

        composeRule.onNodeWithText("Показание").performTextReplacement("10")
        composeRule.onNodeWithText("Сохранить показание").performClick()
        waitForText("Мои счётчики")
        waitForText("Все показания внесены")
        waitForText("10 м³")
        val fiveHundred = Formatters.formatMoney(500.0)
        waitForText(fiveHundred)
        composeRule.onAllNodesWithText(fiveHundred)[0].assertIsDisplayed()

        // 4. История показывает внесённое показание и рассчитанную стоимость.
        composeRule.onNodeWithText("История").performClick()
        waitForText("История показаний")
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

        // История по всем счётчикам.
        composeRule.onNodeWithText("История").performClick()
        waitForText("История показаний")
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
        composeRule.onNodeWithText("Тарифы").performClick()
        waitForText("Вода · Холодная")
        composeRule.onNodeWithText("Вода · Холодная").performClick()
        waitForText("Редактировать тариф")
        composeRule.onNodeWithText("57,2").assertIsDisplayed()
        composeRule.onNodeWithText("57,2").performTextReplacement("100")
        composeRule.onNodeWithText("Сохранить изменения").performScrollTo().performClick()
        waitForText("Вода · Холодная")
        composeRule.onNodeWithContentDescription("Назад").performClick()
        waitForText("Оформление")
        composeRule.onNodeWithText("Счётчики").performClick()
        waitForText("Мои счётчики")

        // Открываем холодную воду: 7,6 м³ × 100 = 760,00 ₽.
        composeRule.onNodeWithText("Холодная вода").performClick()
        waitForText("Показания по месяцам")
        val newColdCost = Formatters.formatMoney(760.0)
        waitForText(newColdCost)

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
}
