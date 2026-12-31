package com.nitish.picsartclone

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

class PixieApp : Application(), Application.ActivityLifecycleCallbacks {
    private var dialog: AlertDialog? = null
    private var askedFolder = false
    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(this)
    }

    private fun apply(tag: String) =
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))

    private fun folderMissing(): Boolean {
        val saved = prefs.getString("folder", null) ?: return true
        return contentResolver.persistedUriPermissions.none { it.uri.toString() == saved && it.isWritePermission }
    }

    private fun chooseFolder(activity: Activity) {
        askedFolder = true
        activity.startActivity(Intent(activity, FolderActivity::class.java))
    }

    private fun chooseLanguage(activity: Activity, firstTime: Boolean) {
        if (dialog?.isShowing == true) return
        val names = arrayOf("English", "\u0939\u093f\u0902\u0926\u0940", "Hinglish")
        val tags = arrayOf("en", "hi", "hi-Latn")
        dialog = AlertDialog.Builder(activity)
            .setTitle(R.string.language)
            .setCancelable(!firstTime)
            .setItems(names) { _, i ->
                prefs.edit().putString("language", tags[i]).apply()
                apply(tags[i])
                if (firstTime && folderMissing()) chooseFolder(activity)
            }
            .show()
    }

    private fun settings(activity: Activity) {
        val items = arrayOf(activity.getString(R.string.language), activity.getString(R.string.save_folder))
        AlertDialog.Builder(activity).setTitle(R.string.settings)
            .setItems(items) { _, i -> if (i == 0) chooseLanguage(activity, false) else chooseFolder(activity) }
            .show()
    }

    override fun onActivityCreated(activity: Activity, state: Bundle?) {
        prefs.getString("language", null)?.let { apply(it) }
    }

    override fun onActivityResumed(activity: Activity) {
        if (activity !is MainActivity) return
        val root = activity.findViewById<FrameLayout>(android.R.id.content)
        if (root.findViewWithTag<View>("settings") == null) {
            val density = resources.displayMetrics.density
            val gear = Button(activity).apply {
                tag = "settings"
                text = "\u2699"
                textSize = 22f
                contentDescription = activity.getString(R.string.settings)
                setTextColor(activity.getColor(R.color.text_primary))
                setBackgroundResource(R.drawable.bg_button_secondary)
                setOnClickListener { settings(activity) }
            }
            val size = (56 * density).toInt()
            root.addView(gear, FrameLayout.LayoutParams(size, size, Gravity.BOTTOM or Gravity.START).apply {
                val margin = (12 * density).toInt()
                setMargins(margin, margin, margin, margin)
            })
        }
        if (!prefs.contains("language")) chooseLanguage(activity, true)
        else if (!askedFolder && folderMissing()) chooseFolder(activity)
    }

    override fun onActivityDestroyed(activity: Activity) {
        if (activity is MainActivity) {
            dialog?.dismiss()
            dialog = null
        }
    }

    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
}
