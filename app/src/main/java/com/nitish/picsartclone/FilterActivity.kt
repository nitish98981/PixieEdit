package com.nitish.picsartclone

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts

class FilterActivity : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private var currentBitmap: Bitmap? = null
    private var filteredBitmap: Bitmap? = null

    private lateinit var sbBrightness: SeekBar
    private lateinit var sbContrast: SeekBar
    private lateinit var sbIntensity: SeekBar
    private lateinit var sbSaturation: SeekBar
    private lateinit var sbVignette: SeekBar
    private lateinit var sbBlur: SeekBar
    private lateinit var tvBrightness: TextView
    private lateinit var tvContrast: TextView
    private lateinit var tvIntensity: TextView
    private lateinit var tvSaturation: TextView
    private lateinit var tvVignette: TextView
    private lateinit var tvBlur: TextView

    private var brightness = 0f
    private var contrast = 1f
    private var intensity = 1f
    private var saturation = 1f
    private var vignette = 0f
    private var blur = 0f

    // currently selected preset matrix (null means no preset, only brightness/contrast)
    private var currentPresetMatrix: ColorMatrix? = null

    private val saveImageLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) saveCurrentBitmap(uri)
    }

    companion object {
        const val EXTRA_IMAGE_URI = "extra_image_uri"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_filter)

        imageView = findViewById(R.id.filterImageView)
        sbBrightness = findViewById(R.id.sbBrightness)
        sbContrast = findViewById(R.id.sbContrast)
        sbIntensity = findViewById(R.id.sbIntensity)
        sbSaturation = findViewById(R.id.sbSaturation)
        sbVignette = findViewById(R.id.sbVignette)
        tvBrightness = findViewById(R.id.tvBrightness)
        tvContrast = findViewById(R.id.tvContrast)
        tvIntensity = findViewById(R.id.tvIntensity)
        tvSaturation = findViewById(R.id.tvSaturation)
        tvVignette = findViewById(R.id.tvVignette)
        val btnBnW = findViewById<Button>(R.id.btnBnW)
        val btnSepia = findViewById<Button>(R.id.btnSepia)
        val btnWarm = findViewById<Button>(R.id.btnWarm)
        val btnCool = findViewById<Button>(R.id.btnCool)
        val btnVintage = findViewById<Button>(R.id.btnVintage)
        val btnInvert = findViewById<Button>(R.id.btnInvert)
        val btnTint = findViewById<Button>(R.id.btnTint)
        val btnReset = findViewById<Button>(R.id.btnReset)
        val btnApply = findViewById<Button>(R.id.btnApply)

        val uriString = intent.getStringExtra(EXTRA_IMAGE_URI)
        val uri = uriString?.let { Uri.parse(it) }
        uri?.let { loadBitmap(it) }

        sbBrightness.max = 200
        sbBrightness.progress = 100
        sbBrightness.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                brightness = (progress - 100).toFloat()
                tvBrightness.text = "Brightness: ${progress - 100}"
                applyCurrentAdjustments()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        sbContrast.max = 200
        sbContrast.progress = 100
        sbContrast.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                contrast = progress / 100f
                tvContrast.text = "Contrast: %.2f".format(contrast)
                applyCurrentAdjustments()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        sbIntensity.max = 100
        sbIntensity.progress = 100
        sbIntensity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                intensity = progress / 100f
                tvIntensity.text = "Intensity: $progress%"
                applyCurrentAdjustments()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        sbSaturation.max = 200
        sbSaturation.progress = 100
        sbSaturation.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                saturation = progress / 100f
                tvSaturation.text = "Saturation: %.2f".format(saturation)
                applyCurrentAdjustments()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        sbVignette.max = 100
        sbVignette.progress = 0
        sbVignette.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                vignette = progress / 100f
                tvVignette.text = "Vignette: $progress%"
                applyCurrentAdjustments()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        sbBlur = findViewById(R.id.sbBlur)
        tvBlur = findViewById(R.id.tvBlur)
        sbBlur.max = 25
        sbBlur.progress = 0
        sbBlur.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                blur = progress.toFloat()
                tvBlur.text = "Blur: $progress%"
                applyCurrentAdjustments()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        btnBnW.setOnClickListener { applyPreset(buildBnWMatrix()) }
        btnSepia.setOnClickListener { applyPreset(buildSepiaMatrix()) }
        btnWarm.setOnClickListener { applyPreset(buildWarmMatrix()) }
        btnCool.setOnClickListener { applyPreset(buildCoolMatrix()) }
        btnVintage.setOnClickListener { applyPreset(buildVintageMatrix()) }
        btnInvert.setOnClickListener { applyPreset(buildInvertMatrix()) }
        btnTint.setOnClickListener { applyPreset(buildTintMatrix()) }

        btnReset.setOnClickListener {
            brightness = 0f
            contrast = 1f
            intensity = 1f
            saturation = 1f
            vignette = 0f
            blur = 0f
            currentPresetMatrix = null
            sbBrightness.progress = 100
            sbContrast.progress = 100
            sbIntensity.progress = 100
            sbSaturation.progress = 100
            sbVignette.progress = 0
            sbBlur.progress = 0
            tvBrightness.text = "Brightness: 0"
            tvContrast.text = "Contrast: 1.00"
            tvIntensity.text = "Intensity: 100%"
            tvSaturation.text = "Saturation: 1.00"
            tvVignette.text = "Vignette: 0%"
            tvBlur.text = "Blur: 0%"
            applyCurrentAdjustments()
        }

        btnApply.setOnClickListener {
            if (commitFilteredResult()) {
                saveImageLauncher.launch("pixieedit-filtered.png")
            }
        }
    }

    private fun loadBitmap(uri: Uri) {
        try {
            val bmp = contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            }
            if (bmp != null) {
                currentBitmap = bmp
                filteredBitmap = bmp.copy(Bitmap.Config.ARGB_8888, true) ?: bmp
                imageView.setImageBitmap(bmp)
            } else {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyPreset(matrix: ColorMatrix) {
        currentPresetMatrix = matrix
        applyCurrentAdjustments()
    }

    private fun applyCurrentAdjustments() {
        val bmp = currentBitmap ?: return
        val baseMatrix = buildContrastBrightnessMatrix(contrast, brightness)
        val combined = ColorMatrix(baseMatrix)
        combined.postConcat(ColorMatrix().apply { setSaturation(saturation) })
        currentPresetMatrix?.let { combined.postConcat(it) }

        val filtered = bmp.copy(Bitmap.Config.ARGB_8888, true) ?: return
        val canvas = Canvas(filtered)
        val paint = Paint()
        paint.colorFilter = ColorMatrixColorFilter(combined)
        canvas.drawBitmap(bmp, 0f, 0f, paint)

        if (vignette > 0f) {
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.RadialGradient(
                    filtered.width / 2f, filtered.height / 2f,
                    maxOf(filtered.width, filtered.height) * 0.7f,
                    intArrayOf(Color.TRANSPARENT, Color.argb((vignette * 220).toInt(), 0, 0, 0)),
                    floatArrayOf(0.45f, 1f),
                    android.graphics.Shader.TileMode.CLAMP
                )
                xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_OVER)
            }
            canvas.drawRect(0f, 0f, filtered.width.toFloat(), filtered.height.toFloat(), vignettePaint)
        }

        if (blur > 0f) {
            val blurRadius = blur.coerceIn(0f, 25f)
            val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                maskFilter = android.graphics.BlurMaskFilter(blurRadius, android.graphics.BlurMaskFilter.Blur.NORMAL)
            }
            val blurBitmap = filtered.extractAlpha(blurPaint, null)
            val blurCanvas = Canvas(filtered)
            val blurDrawPaint = Paint()
            blurDrawPaint.color = Color.TRANSPARENT
            blurDrawPaint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
            blurCanvas.drawPaint(blurDrawPaint)
            blurCanvas.drawBitmap(blurBitmap, 0f, 0f, paint)
        }

        // blend with original based on intensity
        val out = bmp.copy(Bitmap.Config.ARGB_8888, true) ?: return
        val blendCanvas = Canvas(out)
        val origPaint = Paint()
        blendCanvas.drawBitmap(bmp, 0f, 0f, origPaint)
        if (intensity < 1f) {
            val alphaPaint = Paint()
            alphaPaint.alpha = (intensity * 255).toInt().coerceIn(0, 255)
            blendCanvas.drawBitmap(filtered, 0f, 0f, alphaPaint)
        } else {
            blendCanvas.drawBitmap(filtered, 0f, 0f, Paint())
        }
        filtered.recycle()
        showFilteredPreview(out)
    }

    private fun buildContrastBrightnessMatrix(contrast: Float, brightness: Float): ColorMatrix {
        val c = contrast
        val t = (0.5f - c * 0.5f) + (brightness / 200f)
        return ColorMatrix(floatArrayOf(
            c, 0f, 0f, 0f, t,
            0f, c, 0f, 0f, t,
            0f, 0f, c, 0f, t,
            0f, 0f, 0f, 1f, 0f
        ))
    }

    private fun buildBnWMatrix(): ColorMatrix = ColorMatrix(floatArrayOf(
        0.2126f, 0.7152f, 0.0722f, 0f, 0f,
        0.2126f, 0.7152f, 0.0722f, 0f, 0f,
        0.2126f, 0.7152f, 0.0722f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    ))

    private fun buildSepiaMatrix(): ColorMatrix = ColorMatrix(floatArrayOf(
        0.393f, 0.769f, 0.189f, 0f, 0f,
        0.349f, 0.686f, 0.168f, 0f, 0f,
        0.272f, 0.534f, 0.131f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    ))

    private fun buildWarmMatrix(): ColorMatrix = ColorMatrix(floatArrayOf(
        1.2f, 0f, 0f, 0f, 0f,
        0f, 1.05f, 0f, 0f, 0f,
        0f, 0f, 0.9f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    ))

    private fun buildCoolMatrix(): ColorMatrix = ColorMatrix(floatArrayOf(
        0.9f, 0f, 0f, 0f, 0f,
        0f, 1.0f, 0f, 0f, 0f,
        0f, 0f, 1.2f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    ))

    private fun buildVintageMatrix(): ColorMatrix {
        val m = ColorMatrix(floatArrayOf(
            0.9f, 0.1f, 0.1f, 0f, 0f,
            0.1f, 0.85f, 0.1f, 0f, 0f,
            0.1f, 0.1f, 0.7f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        ))
        m.postConcat(ColorMatrix().apply { setSaturation(0.7f) })
        return m
    }

    private fun buildInvertMatrix(): ColorMatrix = ColorMatrix(floatArrayOf(
        -1f, 0f, 0f, 0f, 255f,
        0f, -1f, 0f, 0f, 255f,
        0f, 0f, -1f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f
    ))

    private fun buildTintMatrix(): ColorMatrix = ColorMatrix(floatArrayOf(
        1f, 0f, 0f, 0f, 30f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, -20f,
        0f, 0f, 0f, 1f, 0f
    ))

    private fun showFilteredPreview(bitmap: Bitmap) {
        val previous = filteredBitmap
        filteredBitmap = bitmap
        imageView.setImageBitmap(bitmap)
        if (previous != null && previous !== currentBitmap && previous !== bitmap && !previous.isRecycled) {
            previous.recycle()
        }
    }

    private fun commitFilteredResult(): Boolean {
        val result = filteredBitmap ?: currentBitmap
        if (result == null) {
            Toast.makeText(this, "No image is available to export", Toast.LENGTH_SHORT).show()
            return false
        }

        val previous = currentBitmap
        currentBitmap = result
        filteredBitmap = result
        imageView.setImageBitmap(result)
        if (previous != null && previous !== result && !previous.isRecycled) previous.recycle()
        Toast.makeText(this, "Filter applied", Toast.LENGTH_SHORT).show()
        return true
    }

    private fun saveCurrentBitmap(uri: Uri) {
        val bitmap = currentBitmap ?: run {
            Toast.makeText(this, "No image is available to export", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val saved = contentResolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            } ?: false
            Toast.makeText(
                this,
                if (saved) "Filtered PNG saved" else "Could not save filtered PNG",
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not save filtered PNG", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        imageView.setImageDrawable(null)
        val source = currentBitmap
        val preview = filteredBitmap
        currentBitmap = null
        filteredBitmap = null
        if (source != null && !source.isRecycled) source.recycle()
        if (preview != null && preview !== source && !preview.isRecycled) preview.recycle()
        super.onDestroy()
    }
}
