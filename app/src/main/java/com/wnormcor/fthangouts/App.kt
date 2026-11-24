package com.wnormcor.fthangouts

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.widget.Toast
import java.text.DateFormat
import java.util.Date

/**
 * Tracks foreground/background transitions of the whole app (not of a single screen):
 * when the last started activity stops, the time is saved; when the first one starts
 * again, that time is shown in a Toast. Rotations are ignored.
 */
class App : Application(), Application.ActivityLifecycleCallbacks {
    private var started = 0

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityStarted(activity: Activity) {
        if (started == 0) {
            val t = Prefs.backgroundTime(this)
            if (t > 0) {
                val text = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM).format(Date(t))
                Toast.makeText(this, getString(R.string.last_background, text), Toast.LENGTH_LONG).show()
                Prefs.setBackgroundTime(this, 0L)
            }
        }
        started++
    }

    override fun onActivityStopped(activity: Activity) {
        started--
        if (started == 0 && !activity.isChangingConfigurations) {
            Prefs.setBackgroundTime(this, System.currentTimeMillis())
        }
    }

    override fun onActivityCreated(a: Activity, s: Bundle?) {}
    override fun onActivityResumed(a: Activity) {}
    override fun onActivityPaused(a: Activity) {}
    override fun onActivitySaveInstanceState(a: Activity, s: Bundle) {}
    override fun onActivityDestroyed(a: Activity) {}
}
