package com.nitish.picsartclone

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Bundle
import android.util.AttributeSet
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import java.io.IOException
import kotlin.math.roundToInt

class BackgroundRemovalActivity : AppCompatActivity() {
    private lateinit var preview: ImageView
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private lateinit var retryButton: Button
    private lateinit var saveButton: Button

    private var imageUri: Uri? = null
    private var foregroundBitmap: Bitmap? = null
    private var segmenter: SubjectSegmenter? = null

    private val saveLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) saveCutout(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_background_removal)

        preview = findViewById(R.id.ivRemovedPreview)
        status = findViewById(R.id.tvRemovalStatus)
        progress = findViewById(R.id.progressRemoval)
        retryButton = findViewById(R.id.btnRetryRemoval)
        saveButton = findViewById(R.id.btnSaveCutout)

        retryButton.setOnClickListener { removeBackground() }
        saveButton.setOnClickListener { saveLauncher.launch("pixieedit-cutout.png") }

        imageUri = intent.getStringExtra(EXTRA_IMAGE_URI)?.let(Uri::parse)
        val uri = imageUri
        if (uri == null) {
            showError("Choose a photo first, then try again.")
            return
        }

        preview.setImageURI(uri)
        removeBackground()
    }

    private fun removeBackground() {
        val uri = imageUri ?: run {
            showError("Choose a photo first, then try again.")
            return
        }

        foregroundBitmap = null
        preview.setImageURI(uri)
        saveButton.isEnabled = false
        retryButton.visibility = View.GONE
        progress.visibility = View.VISIBLE
        status.text = "Removing background… First use may take longer while the on-device model loads."

        val inputImage = try {
            InputImage.fromFilePath(this, uri)
        } catch (_: IOException) {
            showError("Could not open this photo. Choose another image and try again.")
            return
        }

        val currentSegmenter = segmenter ?: SubjectSegmentation.getClient(
            SubjectSegmenterOptions.Builder()
                .enableForegroundBitmap()
                .build()
        ).also { segmenter = it }

        currentSegmenter.process(inputImage)
            .addOnSuccessListener { result ->
                val cutout = result.foregroundBitmap
                if (cutout == null) {
                    showError("The model returned no cutout. Please try again.")
                    return@addOnSuccessListener
                }

                foregroundBitmap = cutout
                preview.setImageBitmap(cutout)
                status.text = "Background removed. The checkerboard shows transparent areas."
                progress.visibility = View.GONE
                retryButton.text = "Process again"
                retryButton.visibility = View.VISIBLE
                saveButton.isEnabled = true
            }
            .addOnFailureListener {
                showError("Could not remove the background. Check Google Play services, then try again.")
            }
    }

    private fun showError(message: String) {
        status.text = message
        progress.visibility = View.GONE
        retryButton.text = "Try again"
        retryButton.visibility = View.VISIBLE
        saveButton.isEnabled = false
    }

    private fun saveCutout(uri: Uri) {
        val bitmap = foregroundBitmap ?: run {
            Toast.makeText(this, "Remove the background before saving", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val saved = contentResolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            } ?: false
            Toast.makeText(
                this,
                if (saved) "Transparent PNG saved" else "Could not save the PNG",
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not save the PNG", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        segmenter?.close()
        segmenter = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_IMAGE_URI = "extra_image_uri"
    }
}

class CheckerboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(226, 226, 232) }
    private val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(178, 180, 190) }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cellSize = (24f * resources.displayMetrics.density).coerceAtLeast(1f)
        var row = 0
        var top = 0f
        while (top < height) {
            var column = 0
            var left = 0f
            val bottom = minOf(top + cellSize, height.toFloat())
            while (left < width) {
                val right = minOf(left + cellSize, width.toFloat())
                val paint = if ((row + column) % 2 == 0) lightPaint else darkPaint
                canvas.drawRect(left, top, right, bottom, paint)
                left = right
                column++
            }
            top = bottom
            row++
        }
    }
}
