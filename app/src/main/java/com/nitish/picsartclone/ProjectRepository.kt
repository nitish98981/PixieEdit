package com.nitish.picsartclone

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object ProjectRepository {
    private const val PREFS_NAME = "pixieedit_projects"
    private const val KEY_PROJECTS = "projects"
    private const val KEY_HOME_FOLDER = "home_folder_uri"
    private const val KEY_APP_LANGUAGE = "app_language"
    private const val KEY_LAUNCHED = "app_launched"

    private val gson = Gson()
    private val projectsType = object : TypeToken<List<ProjectItem>>() {}.type

    private val sharedPrefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    lateinit var context: Context
        private set

    private val scope = CoroutineScope(Dispatchers.IO)

    fun init(ctx: Context) {
        if (!::context.isInitialized) {
            context = ctx.applicationContext
        }
    }

    fun launchSettingsIntent() {
        // placeholder for settings activity launch
    }

    // ---- Home Folder ----

    fun setHomeFolderUri(uri: String?) {
        sharedPrefs.edit().putString(KEY_HOME_FOLDER, uri).apply()
    }

    fun getHomeFolderUri(): String? {
        return sharedPrefs.getString(KEY_HOME_FOLDER, null)
    }

    fun clearHomeFolder() {
        sharedPrefs.edit().remove(KEY_HOME_FOLDER).apply()
    }

    // ---- Language ----

    fun setLanguage(code: String) {
        sharedPrefs.edit().putString(KEY_APP_LANGUAGE, code).apply()
    }

    fun getLanguage(): String {
        return sharedPrefs.getString(KEY_APP_LANGUAGE, "en") ?: "en"
    }

    fun isFirstLaunch(): Boolean {
        return !sharedPrefs.getBoolean(KEY_LAUNCHED, false)
    }

    fun markLaunched() {
        sharedPrefs.edit().putBoolean(KEY_LAUNCHED, true).apply()
    }

    // ---- Projects ----

    fun saveProjects(projects: List<ProjectItem>) {
        val json = gson.toJson(projects, projectsType)
        sharedPrefs.edit().putString(KEY_PROJECTS, json).apply()
    }

    fun loadProjects(): List<ProjectItem> {
        val json = sharedPrefs.getString(KEY_PROJECTS, null) ?: return emptyList()
        return gson.fromJson(json, projectsType) ?: emptyList()
    }

    fun addProject(project: ProjectItem) {
        val list = loadProjects().toMutableList()
        list.add(project)
        saveProjects(list)
    }

    fun deleteProject(position: Int): ProjectItem? {
        val list = loadProjects().toMutableList()
        if (position !in list.indices) return null
        val removed = list.removeAt(position)
        saveProjects(list)
        return removed
    }

    fun pinProject(position: Int) {
        val list = loadProjects().toMutableList()
        if (position !in list.indices) return
        val item = list.removeAt(position)
        list.add(0, item.copy(isPinned = true))
        saveProjects(list)
    }

    fun renameProject(position: Int, newTitle: String) {
        val list = loadProjects().toMutableList()
        if (position !in list.indices) return
        list[position] = list[position].copy(title = newTitle)
        saveProjects(list)
    }

    fun updateProjectSize(position: Int, size: Long) {
        val list = loadProjects().toMutableList()
        if (position !in list.indices) return
        list[position] = list[position].copy(sizeBytes = size)
        saveProjects(list)
    }

    fun updateProjectResolution(position: Int, width: Int, height: Int) {
        val list = loadProjects().toMutableList()
        if (position !in list.indices) return
        list[position] = list[position].copy(width = width, height = height)
        saveProjects(list)
    }

    fun updateProjectThumbnail(position: Int, thumbUri: String?) {
        val list = loadProjects().toMutableList()
        if (position !in list.indices) return
        list[position] = list[position].copy(thumbnailUri = thumbUri)
        saveProjects(list)
    }

    fun getProject(position: Int): ProjectItem? {
        val list = loadProjects()
        return if (position in list.indices) list[position] else null
    }

    fun clearProjects() {
        sharedPrefs.edit().remove(KEY_PROJECTS).apply()
    }
}

data class ProjectItem(
    val id: String,
    val title: String,
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = 0,
    val thumbnailUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    var isPinned: Boolean = false
) {
    val resolution: String
        get() = if (width > 0 && height > 0) "${width}x$height" else "-x-"

    val size: String
        get() = if (sizeBytes > 0) formatSize(sizeBytes) else "0 B"

    private fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024
        if (kb < 1024) return "$kb KB"
        return "${(kb / 1024).coerceAtLeast(1)} MB"
    }
}
