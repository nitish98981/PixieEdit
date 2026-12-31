package com.nitish.picsartclone

import android.graphics.*
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import kotlin.concurrent.thread

object CompressTool
object ConvertTool

private fun AppCompatActivity.load(uri: Uri): Bitmap? = runCatching {
    val bitmap = contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it) }!!
    val degrees = contentResolver.openInputStream(uri)!!.use { ExifInterface(it).rotationDegrees }
    if (degrees == 0) bitmap else Bitmap.createBitmap(
        bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees.toFloat()) }, true
    )
}.getOrNull()

private fun encode(source: Bitmap, ext: String, quality: Int): ByteArray {
    var bitmap = source
    if (ext == "jpg") {
        bitmap = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply { drawColor(Color.WHITE); drawBitmap(source, 0f, 0f, null) }
    }
    val format = when (ext) {
        "png" -> Bitmap.CompressFormat.PNG
        "webp" -> Bitmap.CompressFormat.WEBP
        else -> Bitmap.CompressFormat.JPEG
    }
    return ByteArrayOutputStream().also { bitmap.compress(format, quality, it) }.toByteArray()
}

private fun AppCompatActivity.save(bytes: ByteArray, ext: String) {
    val name = "PixieEdit_${System.currentTimeMillis()}.$ext"
    if (writeToFolder(name, "image/" + ext.replace("jpg", "jpeg"), bytes)) {
        Toast.makeText(this, R.string.saved_folder, Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(this, R.string.choose_folder_again, Toast.LENGTH_LONG).show()
        startActivity(Intent(this, FolderActivity::class.java))
    }
}

fun AppCompatActivity.convert(uri: Uri) {
    val bitmap = load(uri) ?: return Toast.makeText(this, R.string.failed, Toast.LENGTH_SHORT).show()
    val types = arrayOf("JPG", "PNG", "WEBP")
    AlertDialog.Builder(this).setTitle(R.string.tool_convert).setItems(types) { _, i ->
        val ext = types[i].lowercase()
        runCatching { encode(bitmap, ext, 95) }.onSuccess { save(it, ext) }
    }.show()
}

fun AppCompatActivity.compress(uri: Uri) {
    val bitmap = load(uri) ?: return Toast.makeText(this, R.string.failed, Toast.LENGTH_SHORT).show()
    val label = TextView(this).apply { setPadding(48, 24, 48, 24) }
    var bytes: ByteArray? = null
    var latest = 70
    fun update(quality: Int) {
        latest = quality
        bytes = null
        label.text = getString(R.string.calculating, quality)
        thread {
            val result = runCatching { encode(bitmap, "jpg", quality) }.getOrNull()
            runOnUiThread {
                if (quality == latest && result != null) {
                    bytes = result
                    label.text = getString(R.string.new_size, quality,
                        Formatter.formatShortFileSize(this, result.size.toLong()))
                }
            }
        }
    }
    val slider = SeekBar(this).apply {
        max = 90
        progress = 60
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) {}
            override fun onStartTrackingTouch(s: SeekBar) {}
            override fun onStopTrackingTouch(s: SeekBar) = update(s.progress + 10)
        })
    }
    val box = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(label)
        addView(slider)
    }
    AlertDialog.Builder(this).setTitle(R.string.tool_compress).setView(box)
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(R.string.save_folder_action) { _, _ ->
            save(bytes ?: encode(bitmap, "jpg", latest), "jpg")
        }.show()
    update(latest)
}
