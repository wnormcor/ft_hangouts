package com.wnormcor.fthangouts

import android.content.Context

object Prefs {
    private const val FILE = "ft_hangouts"
    private const val KEY_COLOR = "header_color"
    private const val KEY_BG_TIME = "background_time"
    const val NO_COLOR = 0

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun headerColor(ctx: Context): Int = sp(ctx).getInt(KEY_COLOR, NO_COLOR)
    fun setHeaderColor(ctx: Context, color: Int) = sp(ctx).edit().putInt(KEY_COLOR, color).apply()

    fun backgroundTime(ctx: Context): Long = sp(ctx).getLong(KEY_BG_TIME, 0L)
    fun setBackgroundTime(ctx: Context, t: Long) = sp(ctx).edit().putLong(KEY_BG_TIME, t).apply()
}
