package com.nitish.picsartclone

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.util.AttributeSet
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.SeekBar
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
    private lateinit var replaceBackgroundButton: Button
    private lateinit var tvEdgeLabel: TextView
    private lateinit var sbEdgeCleanup: SeekBar

    private var imageUri: Uri? = null
    private var foregroundBitmap: Bitmap? = null
    private var compositeBitmap: Bitmap? = null
    private var backgroundBitmap: Bitmap? = null
    private var solidBackgroundColor: Int? = null
    private var edgeCleanup = 0f
    private var segmenter: SubjectSegmenter? = null

    private val backgroundPicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) replaceBackground(uri)
    }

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
        replaceBackgroundButton = findViewById(R.id.btnReplaceBackground)
        tvEdgeLabel = findViewById(R.id.tvEdgeLabel)
        sbEdgeCleanup = findViewById(R.id.sbEdgeCleanup)

        findViewById<Button>(R.id.btnBgColorBlack).setOnClickListener {
            applySolidBackground(Color.BLACK)
        }
        findViewById<Button>(R.id.btnBgColorWhite).setOnClickListener {
            applySolidBackground(Color.WHITE)
        }
        findViewById<Button>(R.id.btnBgColorViolet).setOnClickListener {
            applySolidBackground(Color.rgb(124, 58, 237))
        }
        sbEdgeCleanup.max = 12
        sbEdgeCleanup.progress = 0
        sbEdgeCleanup.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                edgeCleanup = progress.toFloat()
                tvEdgeLabel.text = "Edge cleanup: $progress"
                refreshComposite()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })

        retryButton.setOnClickListener { removeBackground() }
        replaceBackgroundButton.setOnClickListener { toggleBackgroundMode() }
        saveButton.setOnClickListener {
            val name = if (compositeBitmap == null) "pixieedit-cutout.png" else "pixieedit-composite.png"
            saveLauncher.launch(name)
        }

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

        val oldForeground = foregroundBitmap
        val oldComposite = compositeBitmap
        preview.setImageDrawable(null)
        foregroundBitmap = null
        compositeBitmap = null
        solidBackgroundColor = null
        backgroundBitmap?.let { if (!it.isRecycled) it.recycle() }
        backgroundBitmap = null
        if (oldForeground != null && !oldForeground.isRecycled) oldForeground.recycle()
        if (oldComposite != null && oldComposite !== oldForeground && !oldComposite.isRecycled) {
            oldComposite.recycle()
        }
        preview.setImageURI(uri)
        saveButton.isEnabled = false
        replaceBackgroundButton.isEnabled = false
        replaceBackgroundButton.text = "Add background"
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

                if (isDestroyed) {
                    if (!cutout.isRecycled) cutout.recycle()
                    return@addOnSuccessListener
                }

                foregroundBitmap = cutout
                preview.setImageBitmap(cutout)
                status.text = "Background removed. The checkerboard shows transparent areas."
                progress.visibility = View.GONE
                retryButton.text = "Process again"
                retryButton.visibility = View.VISIBLE
                replaceBackgroundButton.text = "Add background"
                replaceBackgroundButton.isEnabled = true
                saveButton.isEnabled = true
            }
            .addOnFailureListener {
                if (!isDestroyed) {
                    showError("Could not remove the background. Check Google Play services, then try again.")
                }
            }
    }

    private fun showError(message: String) {
        status.text = message
        progress.visibility = View.GONE
        retryButton.text = "Try again"
        retryButton.visibility = View.VISIBLE
        replaceBackgroundButton.isEnabled = false
        saveButton.isEnabled = false
    }

    private fun toggleBackgroundMode() {
        val foreground = foregroundBitmap ?: return
        val composite = compositeBitmap
        if (composite == null) {
            backgroundPicker.launch("image/*")
            return
        }

        preview.setImageBitmap(foreground)
        compositeBitmap = null
        solidBackgroundColor = null
        backgroundBitmap?.let { if (!it.isRecycled) it.recycle() }
        backgroundBitmap = null
        if (!composite.isRecycled) composite.recycle()
        replaceBackgroundButton.text = "Add background"
        status.text = "Showing the transparent cutout."
    }

    private fun replaceBackground(uri: Uri) {
        val foreground = foregroundBitmap ?: return
        status.text = "Fitting the replacement background…"
        progress.visibility = View.VISIBLE
        replaceBackgroundButton.isEnabled = false

        var decodedBackground: Bitmap? = null
        try {
            val background = decodeCenterCroppedBackground(uri, foreground.width, foreground.height)
                ?: throw IOException("Could not decode the selected image")
            decodedBackground = background
            solidBackgroundColor = null
            val previousBackground = backgroundBitmap
            backgroundBitmap = background
            decodedBackground = null
            if (previousBackground != null && previousBackground !== background && !previousBackground.isRecycled) {
                previousBackground.recycle()
            }
            val replacement = createComposite(foreground, background)
            showComposite(replacement)
            status.text = "Background replaced. Save the composite or switch back to transparency."
            replaceBackgroundButton.text = "Use transparent background"
            replaceBackgroundButton.isEnabled = true
        } catch (_: Exception) {
            status.text = "Could not use that image as a background. Choose another image and try again."
            replaceBackgroundButton.text = if (compositeBitmap == null) "Add background" else "Use transparent background"
            replaceBackgroundButton.isEnabled = true
            Toast.makeText(this, "Could not replace the background", Toast.LENGTH_SHORT).show()
        } finally {
            decodedBackground?.takeIf { !it.isRecycled }?.recycle()
            progress.visibility = View.GONE
        }
    }

    private fun decodeCenterCroppedBackground(uri: Uri, targetWidth: Int, targetHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || targetWidth <= 0 || targetHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, targetWidth, targetHeight)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val source = contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, options)
        } ?: return null

        try {
            val sourceAspect = source.width.toFloat() / source.height
            val targetAspect = targetWidth.toFloat() / targetHeight
            val cropRect = if (sourceAspect > targetAspect) {
                val cropWidth = (source.height * targetAspect).roundToInt().coerceIn(1, source.width)
                val left = (source.width - cropWidth) / 2
                Rect(left, 0, left + cropWidth, source.height)
            } else {
                val cropHeight = (source.width / targetAspect).roundToInt().coerceIn(1, source.height)
                val top = (source.height - cropHeight) / 2
                Rect(0, top, source.width, top + cropHeight)
            }
            val result = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
            Canvas(result).drawBitmap(
                source,
                cropRect,
                Rect(0, 0, targetWidth, targetHeight),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            return result
        } finally {
            if (!source.isRecycled) source.recycle()
        }
    }

    private fun calculateSampleSize(
        sourceWidth: Int,
        sourceHeight: Int,
        targetWidth: Int,
        targetHeight: Int
    ): Int {
        var sampleSize = 1
        while (sourceWidth / (sampleSize * 2) >= targetWidth &&
            sourceHeight / (sampleSize * 2) >= targetHeight
        ) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun createComposite(foreground: Bitmap, background: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(foreground.width, foreground.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawBitmap(background, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        val foregroundPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (edgeCleanup > 0f) {
            foregroundPaint.maskFilter = BlurMaskFilter(edgeCleanup * 2f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawBitmap(foreground, 0f, 0f, foregroundPaint)
        return result
    }

    private fun showComposite(replacement: Bitmap) {
        val previousComposite = compositeBitmap
        compositeBitmap = replacement
        preview.setImageBitmap(replacement)
        if (previousComposite != null && previousComposite !== replacement &&
            previousComposite !== foregroundBitmap && !previousComposite.isRecycled
        ) {
            previousComposite.recycle()
        }
    }

    private fun applySolidBackground(color: Int) {
        val foreground = foregroundBitmap ?: run {
            Toast.makeText(this, "Remove the background first", Toast.LENGTH_SHORT).show()
            return
        }
        solidBackgroundColor = color
        backgroundBitmap?.let { if (!it.isRecycled) it.recycle() }
        backgroundBitmap = null
        val background = Bitmap.createBitmap(foreground.width, foreground.height, Bitmap.Config.ARGB_8888)
        background.eraseColor(color)
        showComposite(createComposite(foreground, background))
        background.recycle()
        status.text = "Solid background applied. Save the composite or switch back to transparency."
        replaceBackgroundButton.text = "Use transparent background"
        replaceBackgroundButton.isEnabled = true
    }

    private fun refreshComposite() {
        val foreground = foregroundBitmap ?: return
        val solid = solidBackgroundColor
        if (solid != null) {
            val background = Bitmap.createBitmap(foreground.width, foreground.height, Bitmap.Config.ARGB_8888)
            background.eraseColor(solid)
            showComposite(createComposite(foreground, background))
            background.recycle()
            return
        }
        val background = backgroundBitmap ?: return
        if (background.isRecycled) return
        showComposite(createComposite(foreground, background))
    }

    private fun saveCutout(uri: Uri) {
        val bitmap = compositeBitmap ?: foregroundBitmap ?: run {
            Toast.makeText(this, "Remove the background before saving", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val saved = contentResolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            } ?: false
            Toast.makeText(
                this,
                if (saved) "PNG saved" else "Could not save the PNG",
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not save the PNG", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        preview.setImageDrawable(null)
        segmenter?.close()
        segmenter = null
        val foreground = foregroundBitmap
        val composite = compositeBitmap
        val background = backgroundBitmap
        foregroundBitmap = null
        compositeBitmap = null
        backgroundBitmap = null
        if (foreground != null && !foreground.isRecycled) foreground.recycle()
        if (composite != null && composite !== foreground && !composite.isRecycled) composite.recycle()
        if (background != null && !background.isRecycled) background.recycle()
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
