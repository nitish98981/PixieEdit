package com.nitish.picsartclone

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.InputStream

class CropActivity : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private var currentBitmap: Bitmap? = null
    private var rotationDegrees = 0f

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
            rotationDegrees = (rotationDegrees + 90f) % 360f
            applyTransform()
        }

        btnCrop.setOnClickListener {
            // Simple center crop: take middle square of current bitmap
            currentBitmap?.let { bmp ->
                val size = minOf(bmp.width, bmp.height)
                val x = (bmp.width - size) / 2
                val y = (bmp.height - size) / 2
                val cropped = Bitmap.createBitmap(bmp, x, y, size, size)
                currentBitmap = cropped
                rotationDegrees = 0f
                imageView.setImageBitmap(cropped)
            }
        }

        btnSave.setOnClickListener {
            Toast.makeText(this, "Saved (in-memory).", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun loadBitmap(uri: Uri) {
        try {
            val input: InputStream? = contentResolver.openInputStream(uri)
            val bmp = BitmapFactory.decodeStream(input)
            input?.close()
            currentBitmap = bmp
            imageView.setImageBitmap(bmp)
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyTransform() {
        currentBitmap?.let { bmp ->
            val matrix = Matrix()
            matrix.postRotate(rotationDegrees)
            val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
            imageView.setImageBitmap(rotated)
        }
    }

    companion object {
        const val EXTRA_IMAGE_URI = "extra_image_uri"
    }
}