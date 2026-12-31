package com.nitish.picsartclone

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ProjectAdapter(
    private val onItemClick: (ProjectItem, ImageView) -> Unit,
    private val onMenuClick: (ProjectItem, Int) -> Unit
) : RecyclerView.Adapter<ProjectAdapter.ViewHolder>() {

    private val items = mutableListOf<ProjectItem>()
    private val pinnedItems = mutableListOf<ProjectItem>()

    fun setItems(newItems: List<ProjectItem>) {
        // Separate pinned items from regular items
        pinnedItems.clear()
        val regular = mutableListOf<ProjectItem>()
        newItems.forEach { if (it.isPinned) pinnedItems.add(it) else regular.add(it) }
        // Sort pinned items by original position (most recent first)
        pinnedItems.sortByDescending { it.createdAt }
        items.clear()
        items.addAll(pinnedItems)
        items.addAll(regular)
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_project, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val project = items[position]
        holder.bind(project)
    }

    inner class ViewHolder(view: android.view.View) : RecyclerView.ViewHolder(view) {
        private val thumbnail: ImageView = view.findViewById(R.id.projectThumbnail)
        private val title: TextView = view.findViewById(R.id.projectTitle)
        private val resolution: TextView = view.findViewById(R.id.projectResolution)
        private val size: TextView = view.findViewById(R.id.projectSize)
        private val menuBtn: android.widget.Button = view.findViewById(R.id.btnProjectMenu)
        private val root = view

        fun bind(project: ProjectItem) {
            title.text = project.title
            resolution.text = project.resolution
            size.text = project.size

            if (project.thumbnailUri != null) {
                try {
                    thumbnail.setImageURI(Uri.parse(project.thumbnailUri))
                } catch (e: Exception) {
                    thumbnail.setImageResource(R.drawable.ic_placeholder)
                }
            } else {
                thumbnail.setImageResource(R.drawable.ic_placeholder)
            }

            root.setOnClickListener { onItemClick(project, thumbnail) }
            menuBtn.setOnClickListener { onMenuClick(project, adapterPosition) }
        }
    }
}