package com.nitish.picsartclone

import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*

class ProjectsFragment : Fragment() {

    private lateinit var gridLayout: GridLayout
    private lateinit var btnCreateProject: Button
    private lateinit var repository: ProjectRepository
    private val projects = mutableListOf<Project>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_projects, container, false)
        gridLayout = view.findViewById(R.id.projectsGrid)
        btnCreateProject = view.findViewById(R.id.btnCreateProject)
        repository = ProjectRepository(requireContext())

        loadProjects()
        render()

        btnCreateProject.setOnClickListener { showCreateDialog() }
        return view
    }

    private fun loadProjects() {
        projects.clear()
        projects.addAll(repository.loadProjects())
    }

    private fun saveProjects() {
        repository.saveProjects(projects.toList())
    }

    private fun render() {
        gridLayout.removeAllViews()
        val sorted = projects.sortedWith(compareByDescending<Project> { it.pinned }.thenByDescending { it.createdAt })
        if (sorted.isEmpty()) {
            btnCreateProject.visibility = View.VISIBLE
        } else {
            btnCreateProject.visibility = View.GONE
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
                    val p = repository.createProject(name)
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
                    val updated = p.copy(name = name)
                    val idx = projects.indexOfFirst { it.id == p.id }
                    if (idx >= 0) {
                        projects[idx] = updated
                    }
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
