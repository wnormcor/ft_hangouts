package com.wnormcor.fthangouts

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Menu
import android.view.MenuItem

/** Shared header colour handling and the options menu available on every screen. */
open class BaseActivity : Activity() {

    private val colors by lazy {
        listOf(
            getString(R.string.color_default) to Prefs.NO_COLOR,
            getString(R.string.color_blue) to Color.parseColor("#1565C0"),
            getString(R.string.color_green) to Color.parseColor("#2E7D32"),
            getString(R.string.color_red) to Color.parseColor("#C62828"),
            getString(R.string.color_purple) to Color.parseColor("#6A1B9A"),
            getString(R.string.color_orange) to Color.parseColor("#EF6C00"),
            getString(R.string.color_teal) to Color.parseColor("#00796B"),
        )
    }

    override fun onResume() {
        super.onResume()
        applyHeaderColor()
    }

    private fun applyHeaderColor() {
        val color = Prefs.headerColor(this)
        if (color != Prefs.NO_COLOR) actionBar?.setBackgroundDrawable(ColorDrawable(color))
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
            .setItems(colors.map { it.first }.toTypedArray()) { _, i ->
                val color = colors[i].second
                Prefs.setHeaderColor(this, color)
                if (color == Prefs.NO_COLOR) recreate() else applyHeaderColor()
            }
            .show()
    }
}
