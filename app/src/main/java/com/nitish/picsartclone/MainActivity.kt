package com.nitish.picsartclone

import android.content.ContentValues
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.TextUtils
import android.text.format.Formatter
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.io.File

class MainActivity : AppCompatActivity() {
    private lateinit var content: FrameLayout
    private lateinit var tabs: List<Button>
    private var tab = 0
    private var pendingTool: Class<*>? = null

    private val dir by lazy { File(filesDir, "projects").apply { mkdirs() } }
    private val pins by lazy { getSharedPreferences("pins", MODE_PRIVATE) }

    private val picker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        when (val tool = pendingTool) {
            null -> addProject(uri)
            CompressTool::class.java -> compress(uri)
            ConvertTool::class.java -> convert(uri)
            EraseTool::class.java -> erase(uri)
            BackgroundTool::class.java -> open(BackgroundRemovalActivity::class.java, uri)
            else -> open(tool, uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tab = savedInstanceState?.getInt("tab") ?: 0
        pendingTool = savedInstanceState?.getSerializable("tool") as? Class<*>
        val root = column().apply {
            setBackgroundColor(color(R.color.editor_background))
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        val bar = LinearLayout(this)
        tabs = listOf(R.string.tab_projects, R.string.tab_tools).mapIndexed { i, label ->
            button(label) { tab = i; render() }.also {
                bar.addView(it, LinearLayout.LayoutParams(0, dp(48), 1f))
            }
        }
        content = FrameLayout(this)
        root.addView(bar)
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab)
        outState.putSerializable("tool", pendingTool)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int) = ContextCompat.getColor(this, id)
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun text(value: String, size: Float, tint: Int = R.color.text_primary) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color(tint))
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }

    private fun button(label: Int, action: () -> Unit) = Button(this).apply {
        setText(label)
        isAllCaps = false
        setTextColor(color(R.color.text_primary))
        setBackgroundResource(R.drawable.bg_button_secondary)
        setOnClickListener { action() }
    }

    private fun render() {
        tabs.forEachIndexed { i, b ->
            b.setBackgroundResource(if (i == tab) R.drawable.bg_button_primary else R.drawable.bg_button_secondary)
        }
        content.removeAllViews()
        if (tab == 0) showProjects() else showTools()
    }

    private fun showTools() {
        val list = column()
        listOf(
            R.string.tool_compress to CompressTool::class.java,
            R.string.tool_erase to EraseTool::class.java,
            R.string.tool_convert to ConvertTool::class.java,
            R.string.tool_bg to BackgroundRemovalActivity::class.java,
            R.string.tool_add_bg to BackgroundTool::class.java,
            R.string.tool_crop to CropActivity::class.java,
            R.string.tool_filters to FilterActivity::class.java,
            R.string.tool_text to TextEditorActivity::class.java
        ).forEach { (label, target) ->
            val card = button(label) { pendingTool = target; picker.launch("image/*") }
            card.textSize = 18f
            list.addView(card, LinearLayout.LayoutParams(-1, dp(88)).apply { topMargin = dp(12) })
        }
        content.addView(ScrollView(this).apply { addView(list) })
    }

    private fun showProjects() {
        val files = dir.listFiles().orEmpty().sortedWith(
            compareByDescending<File> { pins.getBoolean(it.name, false) }.thenByDescending { it.lastModified() }
        )
        val create = button(R.string.create_project) { pendingTool = null; picker.launch("image/*") }
        if (files.isEmpty()) {
            content.addView(create, FrameLayout.LayoutParams(-2, dp(56), Gravity.CENTER))
            return
        }
        val list = column().apply { setPadding(0, 0, 0, dp(80)) }
        files.forEach { list.addView(row(it)) }
        content.addView(ScrollView(this).apply { addView(list) })
        create.text = "+"
        create.textSize = 24f
        create.setBackgroundResource(R.drawable.bg_button_primary)
        content.addView(create, FrameLayout.LayoutParams(dp(64), dp(64), Gravity.BOTTOM or Gravity.END))
    }

    private fun row(file: File): View {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        val small = BitmapFactory.Options().apply {
            inSampleSize = (maxOf(bounds.outWidth, bounds.outHeight) / 200).coerceAtLeast(1)
        }
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, 0)
        }
        row.addView(ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(BitmapFactory.decodeFile(file.path, small))
        }, LinearLayout.LayoutParams(dp(64), dp(64)))
        val info = column().apply { setPadding(dp(12), 0, dp(8), 0) }
        val mark = if (pins.getBoolean(file.name, false)) "\uD83D\uDCCC " else ""
        info.addView(text(mark + file.nameWithoutExtension, 16f))
        info.addView(text("${bounds.outWidth}x${bounds.outHeight}", 13f, R.color.text_muted))
        info.addView(text(Formatter.formatShortFileSize(this, file.length()), 13f, R.color.text_muted))
        row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(text("\u22EE", 26f).apply {
            gravity = Gravity.CENTER
            setOnClickListener { menu(this, file) }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        return row
    }

    private fun menu(anchor: View, file: File) {
        val pinned = pins.getBoolean(file.name, false)
        val popup = PopupMenu(this, anchor)
        listOf(R.string.save_gallery, R.string.rename, R.string.edit,
            if (pinned) R.string.unpin else R.string.pin, R.string.delete
        ).forEach { popup.menu.add(0, it, 0, it) }
        popup.setOnMenuItemClickListener {
            when (it.itemId) {
                R.string.save_gallery -> saveToGallery(file)
                R.string.rename -> rename(file)
                R.string.edit -> open(TextEditorActivity::class.java, Uri.fromFile(file))
                R.string.delete -> AlertDialog.Builder(this)
                    .setMessage(R.string.delete_confirm)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.delete) { _, _ ->
                        file.delete()
                        pins.edit().remove(file.name).apply()
                        render()
                    }.show()
                else -> {
                    pins.edit().putBoolean(file.name, !pinned).apply()
                    render()
                }
            }
            true
        }
        popup.show()
    }

    private fun rename(file: File) {
        val input = EditText(this).apply { setText(file.nameWithoutExtension); setSingleLine() }
        AlertDialog.Builder(this).setTitle(R.string.rename).setView(input)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val name = input.text.toString().trim().replace("/", "_")
                val target = File(dir, "$name.${file.extension}")
                val pinned = pins.getBoolean(file.name, false)
                if (name.isNotEmpty() && !target.exists() && file.renameTo(target)) {
                    pins.edit().remove(file.name).putBoolean(target.name, pinned).apply()
                    render()
                } else toast(R.string.failed)
            }.show()
    }

    private fun addProject(uri: Uri) {
        val ext = when (contentResolver.getType(uri)) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val file = File(dir, "Project ${System.currentTimeMillis()}.$ext")
        val ok = runCatching {
            contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
        }.isSuccess
        if (!ok) { file.delete(); toast(R.string.failed) }
        render()
    }

    private fun saveToGallery(file: File) {
        val ok = Build.VERSION.SDK_INT >= 29 && runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/" + file.extension.replace("jpg", "jpeg"))
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PixieEdit")
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
            contentResolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
        }.isSuccess
        toast(if (ok) R.string.saved else R.string.failed)
    }

    private fun open(target: Class<*>, uri: Uri) {
        startActivity(Intent(this, target).putExtra(CropActivity.EXTRA_IMAGE_URI, uri.toString()))
    }

    private fun toast(id: Int) = Toast.makeText(this, id, Toast.LENGTH_SHORT).show()
}
