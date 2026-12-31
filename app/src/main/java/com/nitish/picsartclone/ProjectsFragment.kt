package com.nitish.picsartclone

import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class Project(
    val id: Long,
    var name: String,
    val thumbnailPath: String?,
    val resolution: String,
    val sizeBytes: Long,
    var pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

class ProjectsFragment : Fragment() {

    private lateinit var gridLayout: GridLayout
    private lateinit var btnCreateProject: Button
    private val projects = mutableListOf<Project>()
    private val gson = Gson()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_projects, container, false)
        gridLayout = view.findViewById(R.id.projectsGrid)
        btnCreateProject = view.findViewById(R.id.btnCreateProject)

        loadProjects()
        render()

        btnCreateProject.setOnClickListener { showCreateDialog() }
        return view
    }

    private fun projectsFile(): File = File(requireContext().filesDir, "projects.json")

    private fun loadProjects() {
        projects.clear()
        val f = projectsFile()
        if (f.exists()) {
            try {
                val text = FileInputStream(f).bufferedReader().use { it.readText() }
                val type = object : TypeToken<MutableList<Project>>() {}.type
                val list: MutableList<Project> = gson.fromJson(text, type) ?: mutableListOf()
                projects.addAll(list)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun saveProjects() {
        try {
            val text = gson.toJson(projects)
            FileOutputStream(projectsFile()).use { it.write(text.toByteArray()) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun render() {
        gridLayout.removeAllViews()
        val sorted = projects.sortedWith(compareByDescending<Project> { it.pinned }.thenByDescending { it.createdAt })
        if (sorted.isEmpty()) {
            btnCreateProject.visibility = View.VISIBLE
        } else {
            btnCreateProject.visibility = View.GONE
            // floating plus at bottom handled by parent; keep create button hidden when projects exist
        }
        val ctx = requireContext()
        for (p in sorted) {
            val card = createCard(ctx, p)
            gridLayout.addView(card)
        }
    }

    private fun createCard(ctx: Context, p: Project): View {
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 12, 12, 12)
            layoutParams = GridLayout.LayoutParams().apply {
                width = 0
                height = ViewGroup.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            }
            setBackgroundColor(ctx.getColor(R.color.surface_secondary))
        }

        val thumb = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 240
            )
            scaleType = ImageView.ScaleType.CENTER_CROP
            p.thumbnailPath?.let { path ->
                val bmp = BitmapFactory.decodeFile(path)
                if (bmp != null) setImageBitmap(bmp)
            }
        }
        card.addView(thumb)

        val title = TextView(ctx).apply {
            text = p.name
            setTextColor(ctx.getColor(R.color.text_primary))
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        card.addView(title)

        val res = TextView(ctx).apply {
            text = p.resolution
            setTextColor(ctx.getColor(R.color.text_muted))
            textSize = 12f
        }
        card.addView(res)

        val size = TextView(ctx).apply {
            text = formatSize(p.sizeBytes)
            setTextColor(ctx.getColor(R.color.text_muted))
            textSize = 12f
        }
        card.addView(size)

        val menuBtn = ImageButton(ctx).apply {
            setImageResource(android.R.drawable.ic_menu_more)
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setOnClickListener { showMenu(p) }
        }
        card.addView(menuBtn)

        return card
    }

    private fun formatSize(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return String.format("%.0f MB", mb)
    }

    private fun showCreateDialog() {
        val input = EditText(requireContext())
        AlertDialog.Builder(requireContext())
            .setTitle("Create project")
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    val p = Project(
                        id = System.currentTimeMillis(),
                        name = name,
                        thumbnailPath = null,
                        resolution = "1080x1920",
                        sizeBytes = 0L
                    )
                    projects.add(p)
                    saveProjects()
                    render()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showMenu(p: Project) {
        val items = arrayOf("Save to gallery", "Rename", "Edit", "Pin to top", "Delete")
        AlertDialog.Builder(requireContext())
            .setItems(items) { _, which ->
                when (which) {
                    0 -> { /* save to gallery placeholder */ }
                    1 -> renameProject(p)
                    2 -> { /* edit placeholder */ }
                    3 -> { p.pinned = !p.pinned; saveProjects(); render() }
                    4 -> confirmDelete(p)
                }
            }.show()
    }

    private fun renameProject(p: Project) {
        val input = EditText(requireContext()).apply { setText(p.name) }
        AlertDialog.Builder(requireContext())
            .setTitle("Rename")
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    p.name = name
                    saveProjects()
                    render()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(p: Project) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete project?")
            .setMessage("This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                projects.remove(p)
                saveProjects()
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
