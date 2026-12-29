package com.nitish.picsartclone

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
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
import java.io.InputStream

class FilterActivity : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private var currentBitmap: Bitmap? = null
    private var filteredBitmap: Bitmap? = null

    private lateinit var sbBrightness: SeekBar
    private lateinit var sbContrast: SeekBar
    private lateinit var tvBrightness: TextView
    private lateinit var tvContrast: TextView

    private var brightness = 0f   // -100..100 offset
    private var contrast = 1f     // 0.0..2.0 scale

    companion object {
        const val EXTRA_IMAGE_URI = "extra_image_uri"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_filter)

        imageView = findViewById(R.id.filterImageView)
        sbBrightness = findViewById(R.id.sbBrightness)
        sbContrast = findViewById(R.id.sbContrast)
        tvBrightness = findViewById(R.id.tvBrightness)
        tvContrast = findViewById(R.id.tvContrast)
        val btnBnW = findViewById<Button>(R.id.btnBnW)
        val btnSepia = findViewById<Button>(R.id.btnSepia)
        val btnReset = findViewById<Button>(R.id.btnReset)
        val btnApply = findViewById<Button>(R.id.btnApply)

        val uriString = intent.getStringExtra(EXTRA_IMAGE_URI)
        val uri = uriString?.let { Uri.parse(it) }
        uri?.let { loadBitmap(it) }

        // Brightness: range -100 .. 100 (progress 0..200, 100 == zero)
        sbBrightness.max = 200
        sbBrightness.progress = 100
        sbBrightness.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                brightness = (progress - 100).toFloat()
                tvBrightness.text = "Brightness: ${progress - 100}"
                applyContrastBrightness()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        // Contrast: range 0.0 .. 2.0 (progress 0..200, 100 == 1.0)
        sbContrast.max = 200
        sbContrast.progress = 100
        sbContrast.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                contrast = progress / 100f
                tvContrast.text = "Contrast: %.2f".format(contrast)
                applyContrastBrightness()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        btnBnW.setOnClickListener {
            applyBlackAndWhite()
        }

        btnSepia.setOnClickListener {
            applySepia()
        }

        btnReset.setOnClickListener {
            brightness = 0f
            contrast = 1f
            sbBrightness.progress = 100
            sbContrast.progress = 100
            tvBrightness.text = "Brightness: 0"
            tvContrast.text = "Contrast: 1.00"
            applyContrastBrightness()
        }

        btnApply.setOnClickListener {
            filteredBitmap?.let { bmp ->
                currentBitmap = bmp
                imageView.setImageBitmap(bmp)
                Toast.makeText(this, "Filter applied", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadBitmap(uri: Uri) {
        try {
            val input: InputStream? = contentResolver.openInputStream(uri)
            val bmp = BitmapFactory.decodeStream(input)
            input?.close()
            if (bmp != null) {
                currentBitmap = bmp
                filteredBitmap = bmp.copy(bmp.config, true)
                imageView.setImageBitmap(bmp)
            } else {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
        }
    }

    /** Combine contrast + brightness into one ColorMatrix and draw to filteredBitmap. */
    private fun applyContrastBrightness() {
        val bmp = currentBitmap ?: return
        val matrix = buildContrastBrightnessMatrix(contrast, brightness)
        val paint = Paint()
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        val out = bmp.copy(Bitmap.Config.ARGB_8888, true) ?: return
        filteredBitmap = out
        val canvas = android.graphics.Canvas(out)
        canvas.drawBitmap(bmp, 0f, 0f, paint)
        imageView.setImageBitmap(out)
    }

    private fun buildContrastBrightnessMatrix(contrast: Float, brightness: Float): ColorMatrix {
        // contrast scales around 0.5 midpoint; brightness is an additive offset (-100..100)
        val c = contrast
        val t = (0.5f - c * 0.5f) + (brightness / 200f)
        return ColorMatrix(floatArrayOf(
            c, 0f, 0f, 0f, t,
            0f, c, 0f, 0f, t,
            0f, 0f, c, 0f, t,
            0f, 0f, 0f, 1f, 0f
        ))
    }

    private fun applyBlackAndWhite() {
        val bmp = currentBitmap ?: return
        val matrix = ColorMatrix(floatArrayOf(
            0.2126f, 0.7152f, 0.0722f, 0f, 0f,
            0.2126f, 0.7152f, 0.0722f, 0f, 0f,
            0.2126f, 0.7152f, 0.0722f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )) // grayscale luminance
        val paint = Paint()
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        val out = bmp.copy(Bitmap.Config.ARGB_8888, true) ?: return
        filteredBitmap = out
        val canvas = android.graphics.Canvas(out)
        canvas.drawBitmap(bmp, 0f, 0f, paint)
        imageView.setImageBitmap(out)
        // reset sliders
        sbBrightness.progress = 100
        sbContrast.progress = 100
        brightness = 0f
        contrast = 1f
        tvBrightness.text = "Brightness: 0"
        tvContrast.text = "Contrast: 1.00"
    }

    private fun applySepia() {
        val bmp = currentBitmap ?: return
        val matrix = ColorMatrix(floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
            0f, 0f, 0f, 0f, 1f
        ))
        val paint = Paint()
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        val out = bmp.copy(Bitmap.Config.ARGB_8888, true) ?: return
        filteredBitmap = out
        val canvas = android.graphics.Canvas(out)
        canvas.drawBitmap(bmp, 0f, 0f, paint)
        imageView.setImageBitmap(out)
        sbBrightness.progress = 100
        sbContrast.progress = 100
        brightness = 0f
        contrast = 1f
        tvBrightness.text = "Brightness: 0"
        tvContrast.text = "Contrast: 1.00"
    }
}
