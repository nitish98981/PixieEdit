package com.nitish.picsartclone

import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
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
import kotlin.math.roundToInt

enum class CaptionFontStyle(val label: String, val typefaceStyle: Int) {
    REGULAR("Regular", Typeface.NORMAL),
    BOLD("Bold", Typeface.BOLD),
    ITALIC("Italic", Typeface.ITALIC)
}

enum class CaptionOutlineStyle(val label: String, val color: Int?) {
    NONE("None", null),
    BLACK("Black", Color.BLACK),
    WHITE("White", Color.WHITE)
}

enum class CaptionTextAlignment(val label: String, val paintAlign: Paint.Align) {
    LEFT("Left", Paint.Align.LEFT),
    CENTER("Center", Paint.Align.CENTER),
    RIGHT("Right", Paint.Align.RIGHT)
}

private data class CaptionColorOption(val label: String, val color: Int)

data class CaptionLayer(
    var text: String,
    var color: Int = Color.WHITE,
    var sizeSp: Float = 36f,
    var x: Float = 0.5f,
    var y: Float = 0.5f,
    var fontStyle: CaptionFontStyle = CaptionFontStyle.BOLD,
    var outlineStyle: CaptionOutlineStyle = CaptionOutlineStyle.NONE,
    var alignment: CaptionTextAlignment = CaptionTextAlignment.CENTER
)

class TextEditorActivity : AppCompatActivity() {
    private lateinit var editorCanvas: EditorCanvasView
    private lateinit var sizeLabel: TextView
    private lateinit var sizeSeekBar: SeekBar
    private lateinit var fontStyleButton: Button
    private lateinit var outlineButton: Button
    private lateinit var textAlignmentButton: Button
    private lateinit var textColorButton: Button

    private val textColorOptions = listOf(
        CaptionColorOption("White", Color.WHITE),
        CaptionColorOption("Black", Color.BLACK),
        CaptionColorOption("Red", Color.RED),
        CaptionColorOption("Orange", Color.rgb(255, 152, 0)),
        CaptionColorOption("Yellow", Color.YELLOW),
        CaptionColorOption("Green", Color.GREEN),
        CaptionColorOption("Cyan", Color.CYAN),
        CaptionColorOption("Blue", Color.BLUE),
        CaptionColorOption("Purple", Color.rgb(156, 39, 176)),
        CaptionColorOption("Pink", Color.rgb(233, 30, 99))
    )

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
        textColorButton = findViewById(R.id.btnTextColor)
        textColorButton.setOnClickListener { showTextColorPalette() }
        findViewById<Button>(R.id.btnDeleteText).setOnClickListener { deleteSelectedLayer() }
        findViewById<Button>(R.id.btnSaveDesign).setOnClickListener {
            saveImageLauncher.launch("pixieedit-design.png")
        }

        sizeSeekBar = findViewById(R.id.sbTextSize)
        sizeSeekBar.max = 68
        sizeSeekBar.progress = 24
        fontStyleButton = findViewById(R.id.btnFontStyle)
        fontStyleButton.setOnClickListener { cycleSelectedFontStyle() }
        outlineButton = findViewById(R.id.btnTextOutline)
        outlineButton.setOnClickListener { cycleSelectedOutlineStyle() }
        textAlignmentButton = findViewById(R.id.btnTextAlign)
        textAlignmentButton.setOnClickListener { cycleSelectedTextAlignment() }
        editorCanvas.onLayerSelectionChanged = ::updateLayerControls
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
        updateLayerControls(editorCanvas.selectedLayer())
    }

    private fun updateLayerControls(layer: CaptionLayer?) {
        sizeSeekBar.isEnabled = layer != null
        fontStyleButton.isEnabled = layer != null
        outlineButton.isEnabled = layer != null
        textAlignmentButton.isEnabled = layer != null
        textColorButton.isEnabled = layer != null
        if (layer == null) {
            sizeLabel.text = "Size: —"
            fontStyleButton.text = "Font: —"
            outlineButton.text = "Outline: —"
            textAlignmentButton.text = "Align: —"
            textColorButton.text = "Color: —"
            return
        }

        val progress = (layer.sizeSp.roundToInt() - 12).coerceIn(0, sizeSeekBar.max)
        if (sizeSeekBar.progress != progress) sizeSeekBar.progress = progress
        sizeLabel.text = "Size: ${layer.sizeSp.roundToInt()} sp"
        fontStyleButton.text = "Font: ${layer.fontStyle.label}"
        outlineButton.text = "Outline: ${layer.outlineStyle.label}"
        textAlignmentButton.text = "Align: ${layer.alignment.label}"
        textColorButton.text = "Color: ${textColorLabel(layer.color)}"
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

    private fun showTextColorPalette() {
        val layer = editorCanvas.selectedLayer()
        if (layer == null) {
            Toast.makeText(this, "Add or select a text layer first", Toast.LENGTH_SHORT).show()
            return
        }

        val colorLabels = textColorOptions.map { it.label }.toTypedArray()
        val checkedIndex = textColorOptions.indexOfFirst { it.color == layer.color }
        AlertDialog.Builder(this)
            .setTitle("Text color")
            .setSingleChoiceItems(colorLabels, checkedIndex) { dialog, selectedIndex ->
                layer.color = textColorOptions[selectedIndex].color
                updateLayerControls(layer)
                editorCanvas.invalidate()
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun textColorLabel(color: Int): String =
        textColorOptions.firstOrNull { it.color == color }?.label ?: "Custom"

    private fun cycleSelectedFontStyle() {
        val layer = editorCanvas.selectedLayer()
        if (layer == null) {
            Toast.makeText(this, "Add or select a text layer first", Toast.LENGTH_SHORT).show()
            return
        }

        val styles = CaptionFontStyle.values()
        layer.fontStyle = styles[(layer.fontStyle.ordinal + 1) % styles.size]
        updateLayerControls(layer)
        editorCanvas.invalidate()
    }

    private fun cycleSelectedOutlineStyle() {
        val layer = editorCanvas.selectedLayer()
        if (layer == null) {
            Toast.makeText(this, "Add or select a text layer first", Toast.LENGTH_SHORT).show()
            return
        }

        val styles = CaptionOutlineStyle.values()
        layer.outlineStyle = styles[(layer.outlineStyle.ordinal + 1) % styles.size]
        updateLayerControls(layer)
        editorCanvas.invalidate()
    }

    private fun cycleSelectedTextAlignment() {
        val layer = editorCanvas.selectedLayer()
        if (layer == null) {
            Toast.makeText(this, "Add or select a text layer first", Toast.LENGTH_SHORT).show()
            return
        }

        val alignments = CaptionTextAlignment.values()
        layer.alignment = alignments[(layer.alignment.ordinal + 1) % alignments.size]
        updateLayerControls(layer)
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
    private var dragOffsetX = 0f
    private var dragOffsetY = 0f
    private var dragLeftOffset = 0f
    private var dragRightOffset = 0f
    private var dragTopOffset = 0f
    private var dragBottomOffset = 0f

    var onLayerSelectionChanged: ((CaptionLayer?) -> Unit)? = null

    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        setShadowLayer(3f, 1f, 1f, Color.BLACK)
    }
    private val textOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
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
        selectLayer(layers.lastIndex)
        invalidate()
    }

    fun selectedLayer(): CaptionLayer? = layers.getOrNull(selectedIndex)

    fun deleteSelectedLayer(): Boolean {
        if (selectedIndex !in layers.indices) return false
        layers.removeAt(selectedIndex)
        selectedIndex = -1
        if (layers.isEmpty()) {
            onLayerSelectionChanged?.invoke(null)
        } else {
            selectLayer(layers.lastIndex)
        }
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
                refreshPreviewGeometry()
                draggingIndex = layerBounds.indices.reversed().firstOrNull {
                    layerBounds[it].contains(event.x, event.y)
                } ?: -1
                selectLayer(draggingIndex)
                if (draggingIndex in layerBounds.indices) {
                    val selectedBounds = layerBounds[draggingIndex]
                    val layer = layers[draggingIndex]
                    val anchorX = imageBounds.left + layer.x * imageBounds.width()
                    val anchorY = imageBounds.top + layer.y * imageBounds.height()
                    dragOffsetX = event.x - anchorX
                    dragOffsetY = event.y - anchorY
                    dragLeftOffset = selectedBounds.left - anchorX
                    dragRightOffset = selectedBounds.right - anchorX
                    dragTopOffset = selectedBounds.top - anchorY
                    dragBottomOffset = selectedBounds.bottom - anchorY
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (draggingIndex in layers.indices && imageBounds.width() > 0f && imageBounds.height() > 0f) {
                    val layer = layers[draggingIndex]
                    val anchorX = clampAnchor(
                        event.x - dragOffsetX,
                        imageBounds.left - dragLeftOffset,
                        imageBounds.right - dragRightOffset,
                        imageBounds.centerX() - (dragLeftOffset + dragRightOffset) / 2f
                    )
                    val anchorY = clampAnchor(
                        event.y - dragOffsetY,
                        imageBounds.top - dragTopOffset,
                        imageBounds.bottom - dragBottomOffset,
                        imageBounds.centerY() - (dragTopOffset + dragBottomOffset) / 2f
                    )
                    layer.x = ((anchorX - imageBounds.left) / imageBounds.width()).coerceIn(0f, 1f)
                    layer.y = ((anchorY - imageBounds.top) / imageBounds.height()).coerceIn(0f, 1f)
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                performClick()
                draggingIndex = -1
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                draggingIndex = -1
                parent?.requestDisallowInterceptTouchEvent(false)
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
        val previewBounds = if (width > 0 && height > 0) {
            fitRect(bitmap.width, bitmap.height, width.toFloat(), height.toFloat())
        } else {
            imageBounds
        }
        val spToPreviewPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            1f,
            resources.displayMetrics
        )
        val scale = spToPreviewPx * bitmap.width.toFloat() / previewBounds.width().coerceAtLeast(1f)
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
            textPaint.typeface = Typeface.create("sans-serif", layer.fontStyle.typefaceStyle)
            textPaint.textAlign = layer.alignment.paintAlign
            textPaint.textSize = layer.sizeSp * displayScale
            val lines = layer.text.split('\n')
            val fontMetrics = textPaint.fontMetrics
            val lineHeight = (fontMetrics.descent - fontMetrics.ascent) * 1.12f
            val anchorX = bounds.left + layer.x * bounds.width()
            val centerY = bounds.top + layer.y * bounds.height()
            val firstBaseline = centerY - (lines.size - 1) * lineHeight / 2f -
                (fontMetrics.ascent + fontMetrics.descent) / 2f

            layer.outlineStyle.color?.let { outlineColor ->
                textOutlinePaint.color = outlineColor
                textOutlinePaint.typeface = textPaint.typeface
                textOutlinePaint.textAlign = layer.alignment.paintAlign
                textOutlinePaint.textSize = textPaint.textSize
                textOutlinePaint.strokeWidth = maxOf(displayScale * 1.5f, textPaint.textSize * 0.045f)
                lines.forEachIndexed { lineIndex, line ->
                    canvas.drawText(line, anchorX, firstBaseline + lineIndex * lineHeight, textOutlinePaint)
                }
            }

            lines.forEachIndexed { lineIndex, line ->
                canvas.drawText(line, anchorX, firstBaseline + lineIndex * lineHeight, textPaint)
            }

            val hitBounds = calculateLayerBounds(layer, bounds, displayScale)
            layerBounds.add(hitBounds)
            if (includeSelection && index == selectedIndex) {
                canvas.drawRoundRect(hitBounds, 8f * displayScale, 8f * displayScale, outlinePaint)
            }
        }
    }

    private fun refreshPreviewGeometry() {
        val bitmap = image ?: return
        if (width <= 0 || height <= 0) return
        imageBounds = fitRect(bitmap.width, bitmap.height, width.toFloat(), height.toFloat())
        val displayScale = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            1f,
            resources.displayMetrics
        )
        layerBounds.clear()
        layers.forEach { layer ->
            layerBounds.add(calculateLayerBounds(layer, imageBounds, displayScale))
        }
    }

    private fun calculateLayerBounds(layer: CaptionLayer, bounds: RectF, displayScale: Float): RectF {
        textPaint.typeface = Typeface.create("sans-serif", layer.fontStyle.typefaceStyle)
        textPaint.textAlign = layer.alignment.paintAlign
        textPaint.textSize = layer.sizeSp * displayScale
        val lines = layer.text.split('\n')
        val fontMetrics = textPaint.fontMetrics
        val lineHeight = (fontMetrics.descent - fontMetrics.ascent) * 1.12f
        val textWidth = lines.maxOfOrNull { line -> textPaint.measureText(line) } ?: 0f
        val textHeight = maxOf(lineHeight, lines.size * lineHeight)
        val anchorX = bounds.left + layer.x * bounds.width()
        val centerY = bounds.top + layer.y * bounds.height()
        val horizontalPadding = 10f * displayScale
        val minimumHalfWidth = 24f * displayScale
        val verticalPadding = 10f * displayScale
        val horizontalBounds = when (layer.alignment) {
            CaptionTextAlignment.LEFT -> anchorX - horizontalPadding to
                anchorX + maxOf(textWidth, minimumHalfWidth * 2f - horizontalPadding) + horizontalPadding
            CaptionTextAlignment.CENTER -> {
                val halfWidth = maxOf(textWidth / 2f + horizontalPadding, minimumHalfWidth)
                anchorX - halfWidth to anchorX + halfWidth
            }
            CaptionTextAlignment.RIGHT -> anchorX -
                maxOf(textWidth, minimumHalfWidth * 2f - horizontalPadding) - horizontalPadding to
                anchorX + horizontalPadding
        }
        return RectF(
            horizontalBounds.first,
            centerY - textHeight / 2f - verticalPadding,
            horizontalBounds.second,
            centerY + textHeight / 2f + verticalPadding
        )
    }

    private fun selectLayer(index: Int) {
        if (selectedIndex == index) return
        selectedIndex = index
        onLayerSelectionChanged?.invoke(selectedLayer())
    }

    private fun clampAnchor(value: Float, minimum: Float, maximum: Float, fallback: Float): Float {
        return if (minimum <= maximum) value.coerceIn(minimum, maximum) else fallback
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
