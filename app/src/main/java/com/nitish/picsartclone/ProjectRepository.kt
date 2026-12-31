package com.nitish.picsartclone

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class ProjectRepository(private val context: Context) {

    private val gson = Gson()
    private val projectsFile: File
        get() = File(context.filesDir, "projects.json")

    fun loadProjects(): List<Project> {
        if (!projectsFile.exists()) return emptyList()
        return try {
            val text = FileInputStream(projectsFile).bufferedReader().use { it.readText() }
            val type = object : TypeToken<List<Project>>() {}.type
            gson.fromJson(text, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveProjects(projects: List<Project>) {
        try {
            val text = gson.toJson(projects)
            FileOutputStream(projectsFile).use { it.write(text.toByteArray()) }
        } catch (e: Exception) {
            // Log error if needed
        }
    }

    fun createProject(name: String): Project {
        return Project(
            id = System.currentTimeMillis(),
            name = name,
            thumbnailPath = null,
            resolution = "1080x1920",
            sizeBytes = 0L,
            pinned = false,
            createdAt = System.currentTimeMillis()
        )
    }

    fun deleteProject(projects: List<Project>, project: Project): List<Project> {
        return projects.toMutableList().apply { remove(project) }
    }

    fun updateProject(projects: List<Project>, updated: Project): List<Project> {
        return projects.map { if (it.id == updated.id) updated else it }
    }

    fun getPinnedFirst(projects: List<Project>): List<Project> {
        return projects.sortedWith(compareByDescending<Project> { it.pinned }.thenByDescending { it.createdAt })
    }
}