package com.nitish.picsartclone

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var imageView: ImageView
    private var selectedUri: Uri? = null

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            selectedUri = it
            imageView.setImageURI(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        imageView = findViewById(R.id.imageView)
        val btnPick = findViewById<Button>(R.id.btnPickImage)
        btnPick.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        val btnCrop = findViewById<Button>(R.id.btnCrop)
        btnCrop.setOnClickListener {
            selectedUri?.let { uri ->
                val intent = Intent(this, CropActivity::class.java)
                intent.putExtra(CropActivity.EXTRA_IMAGE_URI, uri.toString())
                startActivity(intent)
            }
        }

        val btnFilters = findViewById<Button>(R.id.btnFilters)
        btnFilters.setOnClickListener {
            selectedUri?.let { uri ->
                val intent = Intent(this, FilterActivity::class.java)
                intent.putExtra(FilterActivity.EXTRA_IMAGE_URI, uri.toString())
                startActivity(intent)
            }
        }

        val btnAddText = findViewById<Button>(R.id.btnAddText)
        btnAddText.setOnClickListener {
            selectedUri?.let { uri ->
                val intent = Intent(this, TextEditorActivity::class.java)
                intent.putExtra(TextEditorActivity.EXTRA_IMAGE_URI, uri.toString())
                startActivity(intent)
            }
        }

        findViewById<Button>(R.id.btnRemoveBackground).setOnClickListener {
            val uri = selectedUri
            if (uri == null) {
                Toast.makeText(this, "Choose a photo first", Toast.LENGTH_SHORT).show()
            } else {
                val intent = Intent(this, BackgroundRemovalActivity::class.java)
                intent.putExtra(BackgroundRemovalActivity.EXTRA_IMAGE_URI, uri.toString())
                startActivity(intent)
            }
        }
    }
}
