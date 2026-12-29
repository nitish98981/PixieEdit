package com.nitish.picsartclone

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class CropActivity : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private var currentBitmap: Bitmap? = null

    private val saveImageLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) saveBitmap(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_crop)

        imageView = findViewById(R.id.cropImageView)
        val btnRotate = findViewById<Button>(R.id.btnRotate)
        val btnCrop = findViewById<Button>(R.id.btnCrop)
        val btnSave = findViewById<Button>(R.id.btnSave)

        val uriString = intent.getStringExtra(EXTRA_IMAGE_URI)
        val uri = uriString?.let { Uri.parse(it) }
        uri?.let { loadBitmap(it) }

        btnRotate.setOnClickListener {
            rotateCurrentBitmap()
        }

        btnCrop.setOnClickListener {
            // Simple center crop: take middle square of current bitmap
            currentBitmap?.let { bmp ->
                val size = minOf(bmp.width, bmp.height)
                val x = (bmp.width - size) / 2
                val y = (bmp.height - size) / 2
                val cropped = Bitmap.createBitmap(bmp, x, y, size, size)
                currentBitmap = cropped
                imageView.setImageBitmap(cropped)
                if (cropped !== bmp && !bmp.isRecycled) bmp.recycle()
            }
        }

        btnSave.setOnClickListener {
            if (currentBitmap == null) {
                Toast.makeText(this, "No image is available to save", Toast.LENGTH_SHORT).show()
            } else {
                saveImageLauncher.launch("pixieedit-crop.png")
            }
        }
    }

    private fun loadBitmap(uri: Uri) {
        try {
            val bmp = contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            }
            if (bmp == null) {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
                return
            }
            currentBitmap = bmp
            imageView.setImageBitmap(bmp)
        } catch (_: Exception) {
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun rotateCurrentBitmap() {
        currentBitmap?.let { bmp ->
            try {
                val matrix = Matrix().apply { postRotate(90f) }
                val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                currentBitmap = rotated
                imageView.setImageBitmap(rotated)
                if (rotated !== bmp && !bmp.isRecycled) bmp.recycle()
            } catch (_: Exception) {
                Toast.makeText(this, "Could not rotate image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveBitmap(uri: Uri) {
        val bitmap = currentBitmap ?: run {
            Toast.makeText(this, "No image is available to save", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val saved = contentResolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            } ?: false
            Toast.makeText(
                this,
                if (saved) "Cropped image saved" else "Could not save image",
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not save image", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        imageView.setImageDrawable(null)
        currentBitmap?.takeIf { !it.isRecycled }?.recycle()
        currentBitmap = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_IMAGE_URI = "extra_image_uri"
    }
}
