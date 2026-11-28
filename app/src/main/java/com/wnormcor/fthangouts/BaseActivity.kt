// файл BaseActivity.kt: общий предок всех экранов
// выбираем тему по цвету шапки и даём меню выбора цвета на каждом экране

package com.wnormcor.fthangouts                                         // пакет приложения

import android.app.Activity                                             // базовый класс экрана из Android SDK
import android.app.AlertDialog                                          // окно со списком поверх экрана
import android.os.Bundle                                                // сохранённое состояние экрана
import android.view.Menu                                                // меню в шапке
import android.view.MenuItem                                            // один пункт меню

// [bonus_3] оформление: одна тема на каждый цвет, тема красит шапку, кнопки, поля и пузыри сообщений
open class BaseActivity : Activity() {                                  // open: от класса наследуются экраны приложения

    // один вариант цвета: название, число цвета для настроек и тема
    private class HeaderColor(val name: Int, val value: Int, val theme: Int)

    private val colors = listOf(                                        // все цвета в порядке показа в меню
        // цвет по умолчанию, индиго
        HeaderColor(R.string.color_default, Prefs.NO_COLOR, R.style.AppTheme),
        // синий
        HeaderColor(R.string.color_blue, 0xFF1565C0.toInt(), R.style.AppTheme_Blue),
        // зелёный
        HeaderColor(R.string.color_green, 0xFF2E7D32.toInt(), R.style.AppTheme_Green),
        // красный
        HeaderColor(R.string.color_red, 0xFFC62828.toInt(), R.style.AppTheme_Red),
        // фиолетовый
        HeaderColor(R.string.color_purple, 0xFF6A1B9A.toInt(), R.style.AppTheme_Purple),
        // оранжевый
        HeaderColor(R.string.color_orange, 0xFFEF6C00.toInt(), R.style.AppTheme_Orange),
        // бирюзовый
        HeaderColor(R.string.color_teal, 0xFF00796B.toInt(), R.style.AppTheme_Teal),
    )
    private var appliedColor = Prefs.NO_COLOR                           // с каким цветом нарисован этот экран

    // [11] onCreate: создание любого экрана, вызывается из onCreate каждого наследника
    override fun onCreate(savedInstanceState: Bundle?) {                // получаем сохранённое состояние или null
        // тему выбираем раньше, чем появится первый элемент экрана
        appliedColor = Prefs.headerColor(this)                          // [12] Prefs.headerColor: читаем выбранный цвет
        // ищем тему с таким цветом, не нашли: берём тему по умолчанию
        setTheme(colors.firstOrNull { it.value == appliedColor }?.theme ?: R.style.AppTheme)
        super.onCreate(savedInstanceState)                              // стандартное создание экрана
    }

    // [13] onResume: экран снова перед пользователем
    override fun onResume() {                                           // вызывается системой
        super.onResume()                                                // стандартная часть
        // цвет могли поменять на экране, открытом поверх этого
        if (Prefs.headerColor(this) != appliedColor) recreate()         // пересоздаём экран с новой темой
    }

    // [14] onCreateOptionsMenu: наполняем меню в шапке
    override fun onCreateOptionsMenu(menu: Menu): Boolean {             // получаем пустое или частично заполненное меню
        menuInflater.inflate(R.menu.options, menu)                      // добавляем пункты из res/menu/options.xml
        return true                                                     // true значит, что меню показываем
    }

    // [15] onOptionsItemSelected: нажатие в шапке экрана
    // смотрим, что нажато
    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_color -> { showColorDialog(); true }                // [16] showColorDialog: пункт "цвет заголовка"
        android.R.id.home -> { finish(); true }                         // стрелка назад закрывает экран
        else -> super.onOptionsItemSelected(item)                       // остальное отдаём системе
    }

    // [16] showColorDialog: окно выбора цвета, вызывается из [15] onOptionsItemSelected
    private fun showColorDialog() {                                     // строим и показываем окно
        AlertDialog.Builder(this)                                       // конструктор окна
            .setTitle(R.string.header_color)                            // заголовок окна
            // список названий цветов, i это номер нажатой строки
            .setItems(colors.map { getString(it.name) }.toTypedArray()) { _, i ->
                Prefs.setHeaderColor(this, colors[i].value)             // [17] Prefs.setHeaderColor: запоминаем выбор
                if (colors[i].value != appliedColor) recreate()         // перерисовываем экран, если цвет другой
            }
            .show()                                                     // показываем окно
    }
}
