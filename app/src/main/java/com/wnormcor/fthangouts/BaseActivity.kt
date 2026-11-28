package com.wnormcor.fthangouts

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem

/** Applies the theme of the chosen header colour and provides the options menu of every screen. */
open class BaseActivity : Activity() {

    private class HeaderColor(val name: Int, val value: Int, val theme: Int)

    private val colors = listOf(
        HeaderColor(R.string.color_default, Prefs.NO_COLOR, R.style.AppTheme),
        HeaderColor(R.string.color_blue, 0xFF1565C0.toInt(), R.style.AppTheme_Blue),
        HeaderColor(R.string.color_green, 0xFF2E7D32.toInt(), R.style.AppTheme_Green),
        HeaderColor(R.string.color_red, 0xFFC62828.toInt(), R.style.AppTheme_Red),
        HeaderColor(R.string.color_purple, 0xFF6A1B9A.toInt(), R.style.AppTheme_Purple),
        HeaderColor(R.string.color_orange, 0xFFEF6C00.toInt(), R.style.AppTheme_Orange),
        HeaderColor(R.string.color_teal, 0xFF00796B.toInt(), R.style.AppTheme_Teal),
    )
    private var appliedColor = Prefs.NO_COLOR

    override fun onCreate(savedInstanceState: Bundle?) {
        // The theme has to be chosen before any view is created.
        appliedColor = Prefs.headerColor(this)
        setTheme(colors.firstOrNull { it.value == appliedColor }?.theme ?: R.style.AppTheme)
        super.onCreate(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        // The colour may have been changed on a screen opened above this one.
        if (Prefs.headerColor(this) != appliedColor) recreate()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.options, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_color -> { showColorDialog(); true }
        android.R.id.home -> { finish(); true }
        else -> super.onOptionsItemSelected(item)
    }

    private fun showColorDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.header_color)
            .setItems(colors.map { getString(it.name) }.toTypedArray()) { _, i ->
                Prefs.setHeaderColor(this, colors[i].value)
                if (colors[i].value != appliedColor) recreate()
            }
            .show()
    }
}
