package com.nitish.picsartclone

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.exifinterface.media.ExifInterface

object EraseTool
object BackgroundTool

private class EraseView(context: Context, val bitmap: Bitmap) : View(context) {
    private val canvas = Canvas(bitmap)
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val area = RectF()
    private var lastX = 0f
    private var lastY = 0f

    override fun onDraw(c: Canvas) {
        val scale = minOf(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height)
        val w = bitmap.width * scale
        val h = bitmap.height * scale
        area.set((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2)
        c.drawColor(Color.DKGRAY)
        c.drawBitmap(bitmap, null, area, null)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (area.isEmpty) return true
        val scale = bitmap.width / area.width()
        val x = (event.x - area.left) * scale
        val y = (event.y - area.top) * scale
        parent.requestDisallowInterceptTouchEvent(true)
        brush.strokeWidth = 24 * resources.displayMetrics.density * scale
        if (event.action == MotionEvent.ACTION_DOWN) {
            lastX = x
            lastY = y
        }
        canvas.drawLine(lastX, lastY, x + 0.1f, y, brush)
        lastX = x
        lastY = y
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
            while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > 2560) inSampleSize *= 2
        }
        val decoded = contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, options) }!!
        val degrees = contentResolver.openInputStream(uri)!!.use { ExifInterface(it).rotationDegrees }
        val copy = Bitmap.createBitmap(
            decoded, 0, 0, decoded.width, decoded.height,
            Matrix().apply { postRotate(degrees.toFloat()) }, true
        ).copy(Bitmap.Config.ARGB_8888, true)
        copy.setHasAlpha(true)
        copy
    }.getOrNull() ?: return Toast.makeText(this, R.string.failed, Toast.LENGTH_SHORT).show()

    val view = EraseView(this, bitmap)
    view.minimumHeight = (resources.displayMetrics.heightPixels * 0.6).toInt()
    AlertDialog.Builder(this).setTitle(R.string.tool_erase).setView(view).setCancelable(false)
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(R.string.save_gallery) { _, _ ->
            val ok = Build.VERSION.SDK_INT >= 29 && runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "PixieEdit_${System.currentTimeMillis()}.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PixieEdit")
                }
                val target = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
                contentResolver.openOutputStream(target)!!.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }.isSuccess
            Toast.makeText(this, if (ok) R.string.saved else R.string.failed, Toast.LENGTH_SHORT).show()
        }.show()
}
