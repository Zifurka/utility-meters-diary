package ru.zifurka.metersdiary.ui

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.zifurka.metersdiary.ui.theme.MeterDiaryTheme
import ru.zifurka.metersdiary.util.Formatters
import java.time.YearMonth

/**
 * Интеграционные UI-тесты на JVM (Robolectric + Compose Test).
 * Проверяют реальные переходы между экранами, диалоги и локальное сохранение.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class MeterDiaryUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun clearStorage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("meter_diary", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    private fun launchApp() {
        // Явно создаём свежую ViewModel для каждого теста, чтобы состояние
        // предыдущего сценария не переходило в следующий.
        val application = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MetersViewModel(application)
        composeRule.setContent {
            MeterDiaryTheme {
                MeterDiaryApp(viewModel = viewModel)
            }
        }
    }

    @Test
    fun addMeterEnterReadingAndOpenHistory() {
        launchApp()

        // Пустое состояние.
        composeRule.onNodeWithText("Добавить счётчик").assertIsDisplayed().performClick()

        // Форма нового счётчика: заполняем только тариф, остальное подставлено по умолчанию.
        composeRule.onNodeWithText("Новый счётчик").assertIsDisplayed()
        composeRule.onNodeWithText("Тариф, ₽").performTextInput("50")
        composeRule.onNodeWithText("Добавить счётчик").performScrollTo().performClick()

        // Главный экран: счётчик добавлен, показаний за месяц ещё нет.
        composeRule.onNodeWithText("Мои счётчики").assertIsDisplayed()
        composeRule.onNodeWithText("Холодная вода").assertIsDisplayed()
        composeRule.onNodeWithText("Показания не внесены").assertIsDisplayed()
        composeRule.onNodeWithText("Внесено 0 из 1 показания").assertIsDisplayed()
        composeRule.onAllNodesWithText(Formatters.formatMoney(0.0))[0].assertIsDisplayed()

        // Карточка счётчика и диалог ввода показания.
        composeRule.onNodeWithText("Холодная вода").performClick()
        composeRule.onNodeWithText("Внести показание").performClick()
        composeRule.onNodeWithText("Текущий месяц").assertIsDisplayed()

        // Отрицательное значение отклоняется валидацией.
        composeRule.onNodeWithText("Показание").performTextInput("-5")
        composeRule.onNodeWithText("Сохранить").performClick()
        composeRule.onNodeWithText("Показание не может быть меньше предыдущего: 0 м³")
            .assertIsDisplayed()

        // Исправляем на 10 м³: расход 10 м³, стоимость 10 × 50 = 500 ₽.
        composeRule.onNodeWithText("Показание").performTextReplacement("10")
        composeRule.onNodeWithText("Сохранить").performClick()

        val fiveHundred = Formatters.formatMoney(500.0)
        composeRule.onAllNodesWithText("10 м³")[0].assertIsDisplayed()
        composeRule.onAllNodesWithText(fiveHundred)[0].assertIsDisplayed()

        // Возвращаемся на главный экран — сводка обновилась.
        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.onNodeWithText("Все показания внесены").assertIsDisplayed()
        composeRule.onAllNodesWithText(fiveHundred)[0].assertIsDisplayed()

        // Вкладка «История» показывает внесённое показание.
        composeRule.onNodeWithText("История").performClick()
        composeRule.onNodeWithText("История показаний").assertIsDisplayed()
        composeRule.onNodeWithText("Всего за всё время").assertIsDisplayed()
        composeRule.onAllNodesWithText("1 показание")[0].assertIsDisplayed()
        composeRule.onAllNodesWithText(fiveHundred)[0].assertIsDisplayed()
    }

    @Test
    fun demoDataShowsSummaryMetersAndHistory() {
        launchApp()

        composeRule.onNodeWithText("Посмотреть на демо-данных").performClick()

        val total = Formatters.formatMoney(2550.19)
        composeRule.onNodeWithText("Мои счётчики").assertIsDisplayed()
        composeRule.onNodeWithText(total).assertIsDisplayed()
        composeRule.onNodeWithText("Внесено 2 из 3 показаний").assertIsDisplayed()

        // Карточки трёх счётчиков и статусы показаний.
        composeRule.onNodeWithText("Холодная вода").assertIsDisplayed()
        composeRule.onNodeWithText("Горячая вода").assertIsDisplayed()
        composeRule.onNodeWithText("Электроэнергия").assertIsDisplayed()
        composeRule.onNodeWithText("Ждёт показаний").assertIsDisplayed()
        composeRule.onAllNodesWithText("Внесено")[0].assertIsDisplayed()
        composeRule.onNodeWithText(Formatters.formatMoney(434.72)).assertIsDisplayed()
        composeRule.onNodeWithText(Formatters.formatMoney(2115.47)).assertIsDisplayed()

        // Общая история по всем счётчикам.
        composeRule.onNodeWithText("История").performClick()
        composeRule.onNodeWithText("История показаний").assertIsDisplayed()
        composeRule.onNodeWithText("Всего за всё время").assertIsDisplayed()
        composeRule.onNodeWithText("14 показаний").assertIsDisplayed()

        // Возврат на вкладку счётчиков.
        composeRule.onNodeWithText("Счётчики").performClick()
        composeRule.onNodeWithText("Мои счётчики").assertIsDisplayed()
    }

    @Test
    fun bottomNavigationOpensSettingsStubAndSwitchesTabs() {
        launchApp()

        // Вкладка «Настройки» открывает экран-заглушку с корректным макетом.
        composeRule.onNodeWithText("Настройки").performClick()
        composeRule.onNodeWithText("Настройки скоро появятся").assertIsDisplayed()
        composeRule.onNodeWithText("Оформление").assertIsDisplayed()
        composeRule.onNodeWithText("Напоминания").assertIsDisplayed()
        composeRule.onNodeWithText("Единицы и тарифы").assertIsDisplayed()

        // Переход на соседнюю вкладку «История» и обратно.
        composeRule.onNodeWithText("История").performClick()
        composeRule.onNodeWithText("История пока пуста").assertIsDisplayed()
        composeRule.onNodeWithText("Настройки").performClick()
        composeRule.onNodeWithText("Настройки скоро появятся").assertIsDisplayed()

        // Возврат на главную вкладку «Счётчики».
        composeRule.onNodeWithText("Счётчики").performClick()
        composeRule.onNodeWithText("Добавить счётчик").assertIsDisplayed()
    }

    @Test
    fun editTariffAndDeleteReadingRecalculateSummary() {
        launchApp()
        composeRule.onNodeWithText("Посмотреть на демо-данных").performClick()

        // Открываем холодную воду и меняем тариф 57,20 → 100,00 ₽.
        composeRule.onNodeWithText("Холодная вода").performClick()
        composeRule.onNodeWithContentDescription("Редактировать счётчик").performClick()
        composeRule.onNodeWithText("Редактировать").assertIsDisplayed()
        composeRule.onNodeWithText("Тариф, ₽").performTextReplacement("100")
        composeRule.onNodeWithText("Сохранить изменения").performScrollTo().performClick()

        // 7,6 м³ × 100 ₽ = 760,00 ₽.
        val newColdCost = Formatters.formatMoney(760.0)
        composeRule.onAllNodesWithText(newColdCost)[0].assertIsDisplayed()

        // Открываем показание за текущий месяц и удаляем его.
        composeRule.onNodeWithText(Formatters.formatMonth(YearMonth.now())).performClick()
        composeRule.onNodeWithText("Показание за месяц").assertIsDisplayed()
        composeRule.onNodeWithText("Удалить показание").performClick()
        composeRule.onNodeWithText("Удалить показание?").assertIsDisplayed()
        composeRule.onNodeWithText("Удалить").performClick()

        // Месяц снова без показания: кнопка предлагает его внести.
        composeRule.onNodeWithText("Внести показание").assertIsDisplayed()

        // На главном экране остаётся только расчёт по электроэнергии.
        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.onNodeWithText("Внесено 1 из 3 показаний").assertIsDisplayed()
        composeRule.onAllNodesWithText(Formatters.formatMoney(2115.47))[0].assertIsDisplayed()
    }
}
