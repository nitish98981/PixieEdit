package com.nitish.picsartclone

import android.content.ContentValues
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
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
    val ok = Build.VERSION.SDK_INT >= 29 && runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "PixieEdit_${System.currentTimeMillis()}.$ext")
            put(MediaStore.Images.Media.MIME_TYPE, "image/" + ext.replace("jpg", "jpeg"))
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PixieEdit")
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
        contentResolver.openOutputStream(uri)!!.use { it.write(bytes) }
    }.isSuccess
    Toast.makeText(this, if (ok) R.string.saved else R.string.failed, Toast.LENGTH_SHORT).show()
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
        .setPositiveButton(R.string.save_gallery) { _, _ ->
            save(bytes ?: encode(bitmap, "jpg", latest), "jpg")
        }.show()
    update(latest)
}
