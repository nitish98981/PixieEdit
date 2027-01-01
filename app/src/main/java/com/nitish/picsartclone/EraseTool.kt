package com.nitish.picsartclone

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream

object EraseTool
object BackgroundTool

private class EraseView(context: Context, private val original: Bitmap) : View(context) {
    val result: Bitmap = Bitmap.createBitmap(original.width, original.height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(result).apply { drawBitmap(original, 0f, 0f, null) }
    private val strokes = mutableListOf<Pair<Path, Float>>()
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val area = RectF()
    var brushDp = 24

    override fun onDraw(c: Canvas) {
        val scale = minOf(width.toFloat() / result.width, height.toFloat() / result.height)
        val w = result.width * scale
        val h = result.height * scale
        area.set((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2)
        c.drawColor(Color.DKGRAY)
        c.drawBitmap(result, null, area, null)
    }

    private fun draw(stroke: Pair<Path, Float>) {
        brush.strokeWidth = stroke.second
        canvas.drawPath(stroke.first, brush)
    }

    fun undo() {
        if (strokes.isEmpty()) return
        strokes.removeAt(strokes.lastIndex)
        result.eraseColor(Color.TRANSPARENT)
        canvas.drawBitmap(original, 0f, 0f, null)
        strokes.forEach { draw(it) }
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (area.isEmpty) return true
        parent.requestDisallowInterceptTouchEvent(true)
        val scale = result.width / area.width()
        val x = (event.x - area.left) * scale
        val y = (event.y - area.top) * scale
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            val path = Path().apply { moveTo(x, y); lineTo(x + 0.1f, y) }
            strokes.add(path to brushDp * resources.displayMetrics.density * scale)
        } else {
            strokes.lastOrNull()?.first?.lineTo(x, y)
        }
        strokes.lastOrNull()?.let { draw(it) }
        invalidate()
        return true
    }
}

fun AppCompatActivity.erase(uri: Uri) {
    val bitmap = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > 2048) inSampleSize *= 2
        }
        val decoded = contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, options) }!!
        val degrees = contentResolver.openInputStream(uri)!!.use { ExifInterface(it).rotationDegrees }
        Bitmap.createBitmap(
            decoded, 0, 0, decoded.width, decoded.height,
            Matrix().apply { postRotate(degrees.toFloat()) }, true
        )
    }.getOrNull() ?: return Toast.makeText(this, R.string.failed, Toast.LENGTH_SHORT).show()

    val view = EraseView(this, bitmap)
    val label = TextView(this).apply {
        setText(R.string.brush_size)
        setPadding(32, 8, 32, 0)
    }
    val slider = SeekBar(this).apply {
        max = 72
        progress = 16
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) { view.brushDp = p + 8 }
            override fun onStartTrackingTouch(s: SeekBar) {}
            override fun onStopTrackingTouch(s: SeekBar) {}
        })
    }
    val undo = Button(this).apply {
        setText(R.string.undo)
        setOnClickListener { view.undo() }
    }
    val box = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(view, LinearLayout.LayoutParams(-1, (resources.displayMetrics.heightPixels * 0.5).toInt()))
        addView(label)
        addView(slider)
        addView(undo)
    }
    val dialog = AlertDialog.Builder(this).setTitle(R.string.tool_erase).setView(box).setCancelable(false)
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(R.string.save_folder_action, null)
        .show()
    // Keep the dialog open if saving fails, so the erasing is not lost.
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
        val png = ByteArrayOutputStream().also { view.result.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (writeToFolder("PixieEdit_${System.currentTimeMillis()}.png", "image/png", png.toByteArray())) {
            Toast.makeText(this, R.string.saved_folder, Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        } else {
            Toast.makeText(this, R.string.choose_folder_again, Toast.LENGTH_LONG).show()
            startActivity(Intent(this, FolderActivity::class.java))
        }
    }
}
