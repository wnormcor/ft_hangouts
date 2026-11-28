// файл Prefs.kt: простые настройки, цвет шапки и время ухода в фон
// храним в SharedPreferences, это маленький файл вида "ключ и значение"

package com.wnormcor.fthangouts                                         // пакет приложения

import android.content.Context                                          // доступ к ресурсам и файлам приложения

object Prefs {                                                          // один объект на всё приложение
    private const val FILE = "ft_hangouts"                              // имя файла настроек
    private const val KEY_COLOR = "header_color"                        // ключ цвета шапки
    private const val KEY_BG_TIME = "background_time"                   // ключ времени ухода в фон
    const val NO_COLOR = 0                                              // цвет не выбран, значит по умолчанию

    // [18] sp: открываем файл настроек, вызывается из остальных функций объекта
    // доступ только этому приложению
    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    // [12] headerColor: читаем цвет, вызывается из [11] BaseActivity.onCreate и [13] BaseActivity.onResume
    // [18] sp: нет записи: NO_COLOR
    fun headerColor(ctx: Context): Int = sp(ctx).getInt(KEY_COLOR, NO_COLOR)

    // [17] setHeaderColor: пишем цвет, вызывается из [16] BaseActivity.showColorDialog
    // apply пишет в фоне
    fun setHeaderColor(ctx: Context, color: Int) = sp(ctx).edit().putInt(KEY_COLOR, color).apply()

    // [3] backgroundTime: читаем время, вызывается из [2] App.onActivityStarted
    // нет записи: 0
    fun backgroundTime(ctx: Context): Long = sp(ctx).getLong(KEY_BG_TIME, 0L)

    // [4] setBackgroundTime: пишем время
    // вызывается из [2] App.onActivityStarted и [5] App.onActivityStopped
    // apply пишет в фоне
    fun setBackgroundTime(ctx: Context, t: Long) = sp(ctx).edit().putLong(KEY_BG_TIME, t).apply()
}
