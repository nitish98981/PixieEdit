package com.nitish.picsartclone

import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

data class CaptionLayer(
    var text: String,
    var color: Int = Color.WHITE,
    var sizeSp: Float = 36f,
    var x: Float = 0.5f,
    var y: Float = 0.5f
)

class TextEditorActivity : AppCompatActivity() {
    private lateinit var editorCanvas: EditorCanvasView
    private lateinit var sizeLabel: TextView

    private val saveImageLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) saveDesign(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_text_editor)

        editorCanvas = findViewById(R.id.editorCanvas)
        sizeLabel = findViewById(R.id.tvTextSize)
        loadImage(intent.getStringExtra(EXTRA_IMAGE_URI)?.let(Uri::parse))

        findViewById<Button>(R.id.btnAddText).setOnClickListener { showTextDialog(isNewLayer = true) }
        findViewById<Button>(R.id.btnEditText).setOnClickListener { editSelectedLayer() }
        findViewById<Button>(R.id.btnTextColor).setOnClickListener { cycleSelectedColor() }
        findViewById<Button>(R.id.btnDeleteText).setOnClickListener { deleteSelectedLayer() }
        findViewById<Button>(R.id.btnSaveDesign).setOnClickListener {
            saveImageLauncher.launch("pixieedit-design.png")
        }

        val sizeSeekBar = findViewById<SeekBar>(R.id.sbTextSize)
        sizeSeekBar.max = 68
        sizeSeekBar.progress = 24
        sizeSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                val sizeSp = (progress + 12).toFloat()
                sizeLabel.text = "Size: ${sizeSp.toInt()} sp"
                editorCanvas.selectedLayer()?.sizeSp = sizeSp
                editorCanvas.invalidate()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })
    }

    private fun loadImage(uri: Uri?) {
        if (uri == null) {
            Toast.makeText(this, "Choose a photo first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        try {
            contentResolver.openInputStream(uri)?.use { input ->
                val bitmap = BitmapFactory.decodeStream(input)
                if (bitmap != null) {
                    editorCanvas.setImage(bitmap)
                } else {
                    Toast.makeText(this, "Could not open this photo", Toast.LENGTH_SHORT).show()
                    finish()
                }
            } ?: run {
                Toast.makeText(this, "Could not open this photo", Toast.LENGTH_SHORT).show()
                finish()
            }
        } catch (_: Exception) {
            Toast.makeText(this, "Could not open this photo", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun showTextDialog(isNewLayer: Boolean) {
        val currentText = if (isNewLayer) "" else editorCanvas.selectedLayer()?.text.orEmpty()
        val input = EditText(this).apply {
            hint = "Type your text"
            setText(currentText)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 2
            setSelection(text.length)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (isNewLayer) "Add text" else "Edit text")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Done", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val text = input.text.toString().trim()
                if (text.isEmpty()) {
                    input.error = "Enter some text"
                    return@setOnClickListener
                }

                if (isNewLayer) {
                    editorCanvas.addLayer(CaptionLayer(text))
                } else {
                    editorCanvas.selectedLayer()?.text = text
                    editorCanvas.invalidate()
                }
                dialog.dismiss()
            }
        }
        dialog.show()
        input.requestFocus()
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun editSelectedLayer() {
        if (editorCanvas.selectedLayer() == null) {
            Toast.makeText(this, "Add or select a text layer first", Toast.LENGTH_SHORT).show()
            return
        }
        showTextDialog(isNewLayer = false)
    }

    private fun cycleSelectedColor() {
        val layer = editorCanvas.selectedLayer()
        if (layer == null) {
            Toast.makeText(this, "Add or select a text layer first", Toast.LENGTH_SHORT).show()
            return
        }

        val colors = listOf(Color.WHITE, Color.YELLOW, Color.CYAN, Color.MAGENTA, Color.BLACK)
        val currentIndex = colors.indexOf(layer.color)
        layer.color = colors[(currentIndex + 1) % colors.size]
        editorCanvas.invalidate()
    }

    private fun deleteSelectedLayer() {
        if (!editorCanvas.deleteSelectedLayer()) {
            Toast.makeText(this, "Select a text layer to delete", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveDesign(uri: Uri) {
        val bitmap = editorCanvas.renderImage() ?: run {
            Toast.makeText(this, "Could not render this design", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val saved = contentResolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            } ?: false
            Toast.makeText(
                this,
                if (saved) "Design saved" else "Could not save this design",
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not save this design", Toast.LENGTH_SHORT).show()
        } finally {
            bitmap.recycle()
        }
    }

    companion object {
        const val EXTRA_IMAGE_URI = "extra_image_uri"
    }
}

class EditorCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private var image: Bitmap? = null
    private val layers = mutableListOf<CaptionLayer>()
    private val layerBounds = mutableListOf<RectF>()
    private var imageBounds = RectF()
    private var selectedIndex = -1
    private var draggingIndex = -1

    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        setShadowLayer(3f, 1f, 1f, Color.BLACK)
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    fun setImage(bitmap: Bitmap) {
        image = bitmap
        invalidate()
    }

    fun addLayer(layer: CaptionLayer) {
        layers.add(layer)
        selectedIndex = layers.lastIndex
        invalidate()
    }

    fun selectedLayer(): CaptionLayer? = layers.getOrNull(selectedIndex)

    fun deleteSelectedLayer(): Boolean {
        if (selectedIndex !in layers.indices) return false
        layers.removeAt(selectedIndex)
        selectedIndex = layers.lastIndex
        invalidate()
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bitmap = image ?: return
        imageBounds = fitRect(bitmap.width, bitmap.height, width.toFloat(), height.toFloat())
        canvas.drawColor(Color.rgb(24, 24, 28))
        canvas.drawBitmap(bitmap, null, imageBounds, imagePaint)
        drawLayers(canvas, imageBounds, includeSelection = true)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                draggingIndex = layerBounds.indices.reversed().firstOrNull {
                    layerBounds[it].contains(event.x, event.y)
                } ?: -1
                selectedIndex = draggingIndex
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (draggingIndex in layers.indices && imageBounds.width() > 0f && imageBounds.height() > 0f) {
                    val layer = layers[draggingIndex]
                    layer.x = ((event.x - imageBounds.left) / imageBounds.width()).coerceIn(0.05f, 0.95f)
                    layer.y = ((event.y - imageBounds.top) / imageBounds.height()).coerceIn(0.08f, 0.92f)
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                performClick()
                draggingIndex = -1
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                draggingIndex = -1
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    fun renderImage(): Bitmap? {
        val bitmap = image ?: return null
        val result = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawBitmap(bitmap, 0f, 0f, imagePaint)
        val outputBounds = RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
        val scale = bitmap.width.toFloat() / imageBounds.width().coerceAtLeast(1f)
        drawLayers(canvas, outputBounds, includeSelection = false, scaleOverride = scale)
        return result
    }

    private fun drawLayers(
        canvas: Canvas,
        bounds: RectF,
        includeSelection: Boolean,
        scaleOverride: Float? = null
    ) {
        layerBounds.clear()
        val displayScale = scaleOverride ?: TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            1f,
            resources.displayMetrics
        )
        layers.forEachIndexed { index, layer ->
            textPaint.color = layer.color
            textPaint.textSize = layer.sizeSp * displayScale
            val lines = layer.text.split('\n')
            val fontMetrics = textPaint.fontMetrics
            val lineHeight = (fontMetrics.descent - fontMetrics.ascent) * 1.12f
            val centerX = bounds.left + layer.x * bounds.width()
            val centerY = bounds.top + layer.y * bounds.height()
            val firstBaseline = centerY - (lines.size - 1) * lineHeight / 2f -
                (fontMetrics.ascent + fontMetrics.descent) / 2f
            var textWidth = 0f

            lines.forEachIndexed { lineIndex, line ->
                textWidth = maxOf(textWidth, textPaint.measureText(line))
                canvas.drawText(line, centerX, firstBaseline + lineIndex * lineHeight, textPaint)
            }

            val textHeight = maxOf(lineHeight, lines.size * lineHeight)
            val hitBounds = RectF(
                centerX - maxOf(textWidth / 2f, 24f * displayScale),
                centerY - textHeight / 2f - 10f * displayScale,
                centerX + maxOf(textWidth / 2f, 24f * displayScale),
                centerY + textHeight / 2f + 10f * displayScale
            )
            layerBounds.add(hitBounds)
            if (includeSelection && index == selectedIndex) {
                canvas.drawRoundRect(hitBounds, 8f * displayScale, 8f * displayScale, outlinePaint)
            }
        }
    }

    private fun fitRect(bitmapWidth: Int, bitmapHeight: Int, viewWidth: Float, viewHeight: Float): RectF {
        if (viewWidth <= 0f || viewHeight <= 0f) return RectF()
        val scale = minOf(viewWidth / bitmapWidth, viewHeight / bitmapHeight)
        val fittedWidth = bitmapWidth * scale
        val fittedHeight = bitmapHeight * scale
        val left = (viewWidth - fittedWidth) / 2f
        val top = (viewHeight - fittedHeight) / 2f
        return RectF(left, top, left + fittedWidth, top + fittedHeight)
    }
}
