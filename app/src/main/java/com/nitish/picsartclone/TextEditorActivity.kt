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
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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

enum class CaptionBackgroundStyle(val label: String, val color: Int?) {
    NONE("None", null),
    BLACK("Black", Color.BLACK),
    WHITE("White", Color.WHITE),
    VIOLET("Violet", Color.rgb(124, 58, 237))
}

enum class CaptionShadowStyle(
    val label: String,
    val radiusSp: Float,
    val dxSp: Float,
    val dySp: Float,
    val color: Int
) {
    OFF("Off", 0f, 0f, 0f, Color.TRANSPARENT),
    SOFT("Soft", 2f, 1f, 1.5f, Color.argb(180, 0, 0, 0)),
    STRONG("Strong", 5f, 2f, 3f, Color.argb(235, 0, 0, 0))
}

enum class FrameStyle(val label: String, val color: Int) {
    NONE("None", Color.TRANSPARENT),
    WHITE("White border", Color.WHITE),
    BLACK("Black border", Color.BLACK),
    VIOLET("Violet border", Color.rgb(124, 58, 237))
}

private data class CaptionColorOption(val label: String, val color: Int)
private data class StickerOption(val label: String, val emoji: String)
    private data class DrawPoint(val x: Float, val y: Float)
    private data class DrawStroke(val color: Int, val width: Float, val isEraser: Boolean, val points: MutableList<DrawPoint>)

data class CaptionLayer(
    var text: String,
    var color: Int = Color.WHITE,
    var sizeSp: Float = 36f,
    var x: Float = 0.5f,
    var y: Float = 0.5f,
    var fontStyle: CaptionFontStyle = CaptionFontStyle.BOLD,
    var outlineStyle: CaptionOutlineStyle = CaptionOutlineStyle.NONE,
    var alignment: CaptionTextAlignment = CaptionTextAlignment.CENTER,
    var rotationDegrees: Float = 0f,
    var backgroundStyle: CaptionBackgroundStyle = CaptionBackgroundStyle.NONE,
    var shadowStyle: CaptionShadowStyle = CaptionShadowStyle.SOFT,
    var stickerBitmap: Bitmap? = null
)

data class EditorState(val layers: List<CaptionLayer>, val selectedIndex: Int)

class TextEditorActivity : AppCompatActivity() {
    private lateinit var editorCanvas: EditorCanvasView
    private var isEraserMode = false
    private var brushSize = 5f
    private lateinit var brushSizeSeekBar: SeekBar
    private lateinit var toggleEraserButton: Button
    private lateinit var sizeLabel: TextView
    private lateinit var sizeSeekBar: SeekBar
    private lateinit var fontStyleButton: Button
    private lateinit var outlineButton: Button
    private lateinit var textAlignmentButton: Button
    private lateinit var textColorButton: Button
    private lateinit var rotationButton: Button
    private lateinit var backgroundButton: Button
    private lateinit var shadowButton: Button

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
    private val stickerOptions = listOf(
        StickerOption("Sparkles", "✨"),
        StickerOption("Star", "⭐"),
        StickerOption("Heart", "❤️"),
        StickerOption("Fire", "🔥"),
        StickerOption("Rainbow", "🌈"),
        StickerOption("Flower", "🌸"),
        StickerOption("Butterfly", "🦋"),
        StickerOption("Sun", "☀️"),
        StickerOption("Party popper", "🎉"),
        StickerOption("Balloon", "🎈"),
        StickerOption("Rocket", "🚀"),
        StickerOption("Clapping hands", "👏"),
        StickerOption("Thumbs up", "👍"),
        StickerOption("Smiling face", "😊"),
        StickerOption("Laughing face", "😂"),
        StickerOption("Hundred points", "💯")
    )

    private val saveImageLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) saveDesign(uri)
    }

    private val imageStickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) addImageSticker(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_text_editor)

        editorCanvas = findViewById(R.id.editorCanvas)
        sizeLabel = findViewById(R.id.tvTextSize)
        brushSizeSeekBar = findViewById(R.id.sbBrushSize)
        toggleEraserButton = findViewById(R.id.btnToggleEraser)
        loadImage(intent.getStringExtra(EXTRA_IMAGE_URI)?.let(Uri::parse))

        findViewById<Button>(R.id.btnAddText).setOnClickListener { showTextDialog(isNewLayer = true) }
        findViewById<Button>(R.id.btnAddSticker).setOnClickListener { showStickerPicker() }
        findViewById<Button>(R.id.btnAddImageSticker).setOnClickListener {
            imageStickerLauncher.launch(arrayOf("image/*"))
        }
        val drawModeButton = findViewById<Button>(R.id.btnDrawMode)
        val brushColorButton = findViewById<Button>(R.id.btnBrushColor)
        drawModeButton.setOnClickListener {
            editorCanvas.isDrawingEnabled = !editorCanvas.isDrawingEnabled
            drawModeButton.text = if (editorCanvas.isDrawingEnabled) "Done drawing" else "Draw"
            drawModeButton.isSelected = editorCanvas.isDrawingEnabled
            brushSizeSeekBar.visibility = if (editorCanvas.isDrawingEnabled) View.VISIBLE else View.GONE
            toggleEraserButton.visibility = if (editorCanvas.isDrawingEnabled) View.VISIBLE else View.GONE
            brushColorButton.visibility = if (editorCanvas.isDrawingEnabled && !isEraserMode) View.VISIBLE else View.GONE
        }
        toggleEraserButton.setOnClickListener {
            isEraserMode = !isEraserMode
            editorCanvas.isEraserMode = isEraserMode
            toggleEraserButton.isSelected = isEraserMode
            toggleEraserButton.text = if (isEraserMode) "Brush" else "Eraser"
            brushColorButton.visibility = if (isEraserMode) View.GONE else View.VISIBLE
        }
        brushColorButton.setOnClickListener { showBrushColorPicker(brushColorButton) }
        brushSizeSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                brushSize = progress.coerceAtLeast(1).toFloat()
                editorCanvas.brushSize = brushSize
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })
        findViewById<Button>(R.id.btnClearDrawing).setOnClickListener {
            editorCanvas.clearDrawing()
            Toast.makeText(this, "Drawing cleared", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnUndoDrawing).setOnClickListener {
            val undone = editorCanvas.undoLastDrawingStroke()
            Toast.makeText(
                this,
                if (undone) "Last stroke undone" else "No drawing stroke to undo",
                Toast.LENGTH_SHORT
            ).show()
        }
        findViewById<Button>(R.id.btnEditText).setOnClickListener { editSelectedLayer() }
        textColorButton = findViewById(R.id.btnTextColor)
        textColorButton.setOnClickListener { showTextColorPalette() }
        findViewById<Button>(R.id.btnDeleteText).setOnClickListener { deleteSelectedLayer() }
        findViewById<Button>(R.id.btnBringForward).setOnClickListener { editorCanvas.bringSelectedLayerForward() }
        findViewById<Button>(R.id.btnSendBackward).setOnClickListener { editorCanvas.sendSelectedLayerBackward() }
        findViewById<Button>(R.id.btnUndoLayer).setOnClickListener {
            if (!editorCanvas.undoLayer()) Toast.makeText(this, "Nothing to undo", Toast.LENGTH_SHORT).show()
            else Toast.makeText(this, "Layer change undone", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnRedoLayer).setOnClickListener {
            if (!editorCanvas.redoLayer()) Toast.makeText(this, "Nothing to redo", Toast.LENGTH_SHORT).show()
            else Toast.makeText(this, "Layer change redone", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnSaveDesign).setOnClickListener {
            saveImageLauncher.launch("pixieedit-design.png")
        }
        val frameStyleButton = findViewById<Button>(R.id.btnFrameStyle)
        frameStyleButton.setOnClickListener {
            val styles = FrameStyle.values()
            val next = styles[(editorCanvas.frameStyle.ordinal + 1) % styles.size]
            editorCanvas.frameStyle = next
            frameStyleButton.text = "Frame: ${next.label}"
            editorCanvas.invalidate()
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
        rotationButton = findViewById(R.id.btnTextRotate)
        rotationButton.setOnClickListener { showRotationDialog() }
        backgroundButton = findViewById(R.id.btnTextBackground)
        backgroundButton.setOnClickListener { cycleSelectedBackgroundStyle() }
        shadowButton = findViewById(R.id.btnTextShadow)
        shadowButton.setOnClickListener { cycleSelectedShadowStyle() }
        editorCanvas.onLayerSelectionChanged = ::updateLayerControls
        sizeSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                val sizeSp = (progress + 12).toFloat()
                val layer = editorCanvas.selectedLayer()
                sizeLabel.text = if (layer?.stickerBitmap != null) {
                    "Sticker size: ${sizeSp.toInt()} sp"
                } else {
                    "Size: ${sizeSp.toInt()} sp"
                }
                layer?.sizeSp = sizeSp
                editorCanvas.invalidate()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })
        updateLayerControls(editorCanvas.selectedLayer())
    }

    private fun updateLayerControls(layer: CaptionLayer?) {
        val isTextLayer = layer != null && layer.stickerBitmap == null
        sizeSeekBar.isEnabled = layer != null
        fontStyleButton.isEnabled = isTextLayer
        outlineButton.isEnabled = isTextLayer
        textAlignmentButton.isEnabled = isTextLayer
        textColorButton.isEnabled = isTextLayer
        rotationButton.isEnabled = layer != null
        backgroundButton.isEnabled = isTextLayer
        shadowButton.isEnabled = isTextLayer
        if (layer == null) {
            sizeLabel.text = "Size: —"
            fontStyleButton.text = "Font: —"
            outlineButton.text = "Outline: —"
            textAlignmentButton.text = "Align: —"
            textColorButton.text = "Color: —"
            rotationButton.text = "Rotate: —"
            backgroundButton.text = "Background: —"
            shadowButton.text = "Shadow: —"
            return
        }

        if (layer.stickerBitmap != null) {
            val progress = (layer.sizeSp.roundToInt() - 12).coerceIn(0, sizeSeekBar.max)
            if (sizeSeekBar.progress != progress) sizeSeekBar.progress = progress
            sizeLabel.text = "Sticker size: ${layer.sizeSp.roundToInt()} sp"
            fontStyleButton.text = "Font: —"
            outlineButton.text = "Outline: —"
            textAlignmentButton.text = "Align: —"
            textColorButton.text = "Color: —"
            rotationButton.text = "Rotate: ${layer.rotationDegrees.roundToInt()}°"
            backgroundButton.text = "Background: —"
            shadowButton.text = "Shadow: —"
            return
        }

        val progress = (layer.sizeSp.roundToInt() - 12).coerceIn(0, sizeSeekBar.max)
        if (sizeSeekBar.progress != progress) sizeSeekBar.progress = progress
        sizeLabel.text = "Size: ${layer.sizeSp.roundToInt()} sp"
        fontStyleButton.text = "Font: ${layer.fontStyle.label}"
        outlineButton.text = "Outline: ${layer.outlineStyle.label}"
        textAlignmentButton.text = "Align: ${layer.alignment.label}"
        textColorButton.text = "Color: ${textColorLabel(layer.color)}"
        rotationButton.text = "Rotate: ${layer.rotationDegrees.roundToInt()}°"
        backgroundButton.text = "Background: ${layer.backgroundStyle.label}"
        shadowButton.text = "Shadow: ${layer.shadowStyle.label}"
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
                    editorCanvas.selectedLayer()?.let { l -> editorCanvas.pushUndoState() ; l.text = text }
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
        val layer = editorCanvas.selectedLayer()
        if (layer == null) {
            Toast.makeText(this, "Add or select a text layer first", Toast.LENGTH_SHORT).show()
            return
        }
        if (layer.stickerBitmap != null) {
            Toast.makeText(this, "Image stickers can be moved and resized", Toast.LENGTH_SHORT).show()
            return
        }
        showTextDialog(isNewLayer = false)
    }

    private fun addImageSticker(uri: Uri) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                Toast.makeText(this, "Could not open this sticker image", Toast.LENGTH_SHORT).show()
                return
            }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 2048 || bounds.outHeight / sampleSize > 2048) {
                sampleSize *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
            if (bitmap == null) {
                Toast.makeText(this, "Could not open this sticker image", Toast.LENGTH_SHORT).show()
                return
            }
            editorCanvas.addLayer(
                CaptionLayer(
                    text = "",
                    sizeSp = 112f,
                    fontStyle = CaptionFontStyle.REGULAR,
                    shadowStyle = CaptionShadowStyle.OFF,
                    stickerBitmap = bitmap
                )
            )
        } catch (_: Exception) {
            Toast.makeText(this, "Could not open this sticker image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showStickerPicker() {
        val stickerDialog = AlertDialog.Builder(this)
            .setTitle("Choose a sticker")
            .setNegativeButton("Cancel", null)
            .create()

        val grid = GridLayout(this).apply {
            columnCount = 4
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        stickerOptions.forEachIndexed { index, option ->
            val stickerButton = Button(this).apply {
                text = option.emoji
                textSize = 30f
                contentDescription = option.label
                isAllCaps = false
                minWidth = 0
                minimumWidth = 0
                minHeight = dp(68)
                minimumHeight = dp(68)
                setPadding(dp(2), dp(2), dp(2), dp(2))
                setOnClickListener {
                    editorCanvas.addLayer(
                        CaptionLayer(
                            text = option.emoji,
                            sizeSp = 64f,
                            fontStyle = CaptionFontStyle.REGULAR
                        )
                    )
                    stickerDialog.dismiss()
                }
            }
            val layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(index / 4, 1f),
                GridLayout.spec(index % 4, 1f)
            ).apply {
                width = 0
                height = dp(72)
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            grid.addView(stickerButton, layoutParams)
        }

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            addView(
                grid,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        stickerDialog.setView(scrollView)
        stickerDialog.show()
    }

    private fun showBrushColorPicker(button: Button) {
        val colors = intArrayOf(
            Color.WHITE, Color.BLACK, Color.RED, Color.rgb(255, 152, 0), Color.YELLOW,
            Color.GREEN, Color.CYAN, Color.BLUE, Color.rgb(156, 39, 176), Color.rgb(233, 30, 99)
        )
        val labels = arrayOf("White", "Black", "Red", "Orange", "Yellow", "Green", "Cyan", "Blue", "Purple", "Pink")
        AlertDialog.Builder(this)
            .setTitle("Brush color")
            .setItems(labels) { _, which ->
                editorCanvas.brushColor = colors[which]
                button.text = "Brush: ${labels[which]}"
            }
            .show()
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
        editorCanvas.pushUndoState()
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
        editorCanvas.pushUndoState()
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
        editorCanvas.pushUndoState()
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

    private fun showRotationDialog() {
        editorCanvas.pushUndoState()
        val layer = editorCanvas.selectedLayer()
        if (layer == null) {
            Toast.makeText(this, "Add or select a text layer first", Toast.LENGTH_SHORT).show()
            return
        }

        val originalRotation = layer.rotationDegrees
        val angleLabel = TextView(this).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            textSize = 16f
            text = "Rotation: ${originalRotation.roundToInt()}°"
        }
        val angleSeekBar = SeekBar(this).apply {
            max = 360
            progress = (originalRotation.roundToInt() + 180).coerceIn(0, max)
        }
        angleSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                layer.rotationDegrees = (progress - 180).toFloat()
                angleLabel.text = "Rotation: ${layer.rotationDegrees.roundToInt()}°"
                updateLayerControls(layer)
                editorCanvas.invalidate()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(angleLabel, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
            addView(angleSeekBar, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }

        fun restoreRotation() {
            layer.rotationDegrees = originalRotation
            updateLayerControls(layer)
            editorCanvas.invalidate()
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Rotate text")
            .setView(content)
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Reset", null)
            .setPositiveButton("Apply", null)
            .create()
        dialog.setOnCancelListener { restoreRotation() }
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                restoreRotation()
                dialog.dismiss()
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                angleSeekBar.progress = 180
                layer.rotationDegrees = 0f
                angleLabel.text = "Rotation: 0°"
                updateLayerControls(layer)
                editorCanvas.invalidate()
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private fun cycleSelectedBackgroundStyle() {
        editorCanvas.pushUndoState()
        val layer = editorCanvas.selectedLayer()
        if (layer == null) {
            Toast.makeText(this, "Add or select a text layer first", Toast.LENGTH_SHORT).show()
            return
        }

        val styles = CaptionBackgroundStyle.values()
        layer.backgroundStyle = styles[(layer.backgroundStyle.ordinal + 1) % styles.size]
        updateLayerControls(layer)
        editorCanvas.invalidate()
    }

    private fun cycleSelectedShadowStyle() {
        editorCanvas.pushUndoState()
        val layer = editorCanvas.selectedLayer()
        if (layer == null) {
            Toast.makeText(this, "Add or select a text layer first", Toast.LENGTH_SHORT).show()
            return
        }

        val styles = CaptionShadowStyle.values()
        layer.shadowStyle = styles[(layer.shadowStyle.ordinal + 1) % styles.size]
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

    override fun onDestroy() {
        if (::editorCanvas.isInitialized) editorCanvas.releaseBitmaps()
        super.onDestroy()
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
    private val undoStack = mutableListOf<EditorState>()
    private val redoStack = mutableListOf<EditorState>()
    private var imageBounds = RectF()
    private val drawStrokes = mutableListOf<DrawStroke>()
    private var activeStroke: DrawStroke? = null
    var isDrawingEnabled: Boolean = false
    var isEraserMode: Boolean = false
    var brushColor: Int = Color.WHITE
    var brushSize: Float = 5f
    var frameStyle: FrameStyle = FrameStyle.NONE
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
    }
    private val textOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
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
        pushUndo()
        layers.add(layer)
        selectLayer(layers.lastIndex)
        invalidate()
    }

    fun selectedLayer(): CaptionLayer? = layers.getOrNull(selectedIndex)

    fun deleteSelectedLayer(): Boolean {
        if (selectedIndex !in layers.indices) return false
        pushUndo()
        layers.removeAt(selectedIndex).stickerBitmap?.let { sticker ->
            if (!sticker.isRecycled) sticker.recycle()
        }
        selectedIndex = -1
        if (layers.isEmpty()) {
            onLayerSelectionChanged?.invoke(null)
        } else {
            selectLayer(layers.lastIndex)
        }
        invalidate()
        return true
    }

    fun bringSelectedLayerForward() {
        if (selectedIndex !in layers.indices || selectedIndex == layers.lastIndex) return
        pushUndo()
        val layer = layers.removeAt(selectedIndex)
        layers.add(selectedIndex + 1, layer)
        selectedIndex += 1
        onLayerSelectionChanged?.invoke(selectedLayer())
        invalidate()
    }

    fun sendSelectedLayerBackward() {
        if (selectedIndex !in layers.indices || selectedIndex == 0) return
        pushUndo()
        val layer = layers.removeAt(selectedIndex)
        layers.add(selectedIndex - 1, layer)
        selectedIndex -= 1
        onLayerSelectionChanged?.invoke(selectedLayer())
        invalidate()
    }

    fun undoLayer(): Boolean {
        if (undoStack.isEmpty()) return false
        redoStack.add(snapshot())
        restore(undoStack.removeAt(undoStack.lastIndex))
        return true
    }

    fun redoLayer(): Boolean {
        if (redoStack.isEmpty()) return false
        undoStack.add(snapshot())
        restore(redoStack.removeAt(redoStack.lastIndex))
        return true
    }

    private fun pushUndo() {
        undoStack.add(snapshot())
        redoStack.clear()
        if (undoStack.size > 50) undoStack.removeAt(0)
    }

    fun pushUndoState() = pushUndo()
    private fun snapshot() = EditorState(layers.map { it.copy() }, selectedIndex)

    private fun restore(state: EditorState) {
        layers.clear()
        layers.addAll(state.layers.map { it.copy() })
        selectedIndex = state.selectedIndex.coerceIn(-1, layers.lastIndex)
        onLayerSelectionChanged?.invoke(selectedLayer())
        invalidate()
    }

    fun releaseBitmaps() {
        image?.takeIf { !it.isRecycled }?.recycle()
        image = null
        layers.forEach { layer ->
            layer.stickerBitmap?.takeIf { !it.isRecycled }?.recycle()
            layer.stickerBitmap = null
        }
        layers.clear()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bitmap = image ?: return
        imageBounds = fitRect(bitmap.width, bitmap.height, width.toFloat(), height.toFloat())
        canvas.drawColor(Color.rgb(24, 24, 28))
        canvas.drawBitmap(bitmap, null, imageBounds, imagePaint)
        drawFreehand(canvas, imageBounds)
        drawLayers(canvas, imageBounds, includeSelection = true)
        drawFramePreview(canvas, imageBounds)
    }

    private fun drawFramePreview(canvas: Canvas, bounds: RectF) {
        if (frameStyle == FrameStyle.NONE) return
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameStyle.color
            style = Paint.Style.STROKE
            strokeWidth = 6f * TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 1f, resources.displayMetrics
            )
            strokeJoin = Paint.Join.ROUND
        }
        val inset = framePaint.strokeWidth / 2f
        canvas.drawRoundRect(
            bounds.left + inset, bounds.top + inset,
            bounds.right - inset, bounds.bottom - inset,
            8f * TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1f, resources.displayMetrics),
            8f * TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1f, resources.displayMetrics),
            framePaint
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isDrawingEnabled) return handleDrawingTouch(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                refreshPreviewGeometry()
                draggingIndex = layerBounds.indices.reversed().firstOrNull {
                    hitTestLayer(it, event.x, event.y)
                } ?: -1
                selectLayer(draggingIndex)
                if (draggingIndex in layerBounds.indices) {
                    val selectedBounds = layerBounds[draggingIndex]
                    val layer = layers[draggingIndex]
                    val anchorX = imageBounds.left + layer.x * imageBounds.width()
                    val anchorY = imageBounds.top + layer.y * imageBounds.height()
                    val rotatedBounds = calculateRotatedBounds(layer, selectedBounds, anchorX, anchorY)
                    dragOffsetX = event.x - anchorX
                    dragOffsetY = event.y - anchorY
                    dragLeftOffset = rotatedBounds.left - anchorX
                    dragRightOffset = rotatedBounds.right - anchorX
                    dragTopOffset = rotatedBounds.top - anchorY
                    dragBottomOffset = rotatedBounds.bottom - anchorY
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

    private fun handleDrawingTouch(event: MotionEvent): Boolean {
        if (imageBounds.isEmpty || !imageBounds.contains(event.x, event.y)) {
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                activeStroke = null
                parent?.requestDisallowInterceptTouchEvent(false)
            }
            return true
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val point = normalizedPoint(event.x, event.y, imageBounds)
                activeStroke = DrawStroke(brushColor, brushSize, isEraserMode, mutableListOf(point)).also(drawStrokes::add)
                parent?.requestDisallowInterceptTouchEvent(true)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val stroke = activeStroke ?: return true
                for (i in 0 until event.historySize) {
                    stroke.points.add(normalizedPoint(event.getHistoricalX(i), event.getHistoricalY(i), imageBounds))
                }
                stroke.points.add(normalizedPoint(event.x, event.y, imageBounds))
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                activeStroke?.points?.add(normalizedPoint(event.x, event.y, imageBounds))
                activeStroke = null
                parent?.requestDisallowInterceptTouchEvent(false)
                invalidate()
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                activeStroke = null
                parent?.requestDisallowInterceptTouchEvent(false)
                invalidate()
                return true
            }
        }
        return true
    }

    fun clearDrawing() {
        drawStrokes.clear()
        activeStroke = null
        invalidate()
    }

    fun undoLastDrawingStroke(): Boolean {
        val stroke = activeStroke
        if (stroke != null) {
            drawStrokes.remove(stroke)
            activeStroke = null
        } else if (drawStrokes.isNotEmpty()) {
            drawStrokes.removeAt(drawStrokes.lastIndex)
        } else {
            return false
        }
        invalidate()
        return true
    }

    private fun normalizedPoint(x: Float, y: Float, bounds: RectF) = DrawPoint(
        ((x - bounds.left) / bounds.width()).coerceIn(0f, 1f),
        ((y - bounds.top) / bounds.height()).coerceIn(0f, 1f)
    )

    private fun drawFreehand(canvas: Canvas, bounds: RectF, scaleOverride: Float? = null) {
        val displayScale = scaleOverride ?: resources.displayMetrics.density
        val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        drawStrokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            if (stroke.isEraser) {
                brush.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
                brush.color = Color.TRANSPARENT
            } else {
                brush.xfermode = null
                brush.color = stroke.color
            }
            brush.strokeWidth = stroke.width * displayScale
            val path = android.graphics.Path()
            val first = stroke.points.first()
            val firstX = bounds.left + first.x * bounds.width()
            val firstY = bounds.top + first.y * bounds.height()
            path.moveTo(firstX, firstY)
            if (stroke.points.size == 1) {
                canvas.drawCircle(firstX, firstY, brush.strokeWidth / 2f, Paint(brush).apply { style = Paint.Style.FILL })
            } else {
                stroke.points.drop(1).forEach { point ->
                    path.lineTo(bounds.left + point.x * bounds.width(), bounds.top + point.y * bounds.height())
                }
                canvas.drawPath(path, brush)
            }
        }
        brush.xfermode = null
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
        drawFreehand(canvas, outputBounds, bitmap.width.toFloat() / previewBounds.width().coerceAtLeast(1f))
        drawLayers(canvas, outputBounds, includeSelection = false, scaleOverride = scale)
        drawFrame(canvas, outputBounds)
        return result
    }

    private fun drawFrame(canvas: Canvas, bounds: RectF) {
        if (frameStyle == FrameStyle.NONE) return
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameStyle.color
            style = Paint.Style.STROKE
            strokeWidth = 12f
            strokeJoin = Paint.Join.ROUND
        }
        val inset = framePaint.strokeWidth / 2f
        canvas.drawRoundRect(
            bounds.left + inset,
            bounds.top + inset,
            bounds.right - inset,
            bounds.bottom - inset,
            16f,
            16f,
            framePaint
        )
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
            val sticker = layer.stickerBitmap
            if (sticker != null) {
                val maxSide = layer.sizeSp * displayScale
                val aspect = sticker.width.toFloat() / sticker.height.coerceAtLeast(1)
                val stickerWidth = if (aspect >= 1f) maxSide else maxSide * aspect
                val stickerHeight = if (aspect >= 1f) maxSide / aspect else maxSide
                val anchorX = bounds.left + layer.x * bounds.width()
                val anchorY = bounds.top + layer.y * bounds.height()
                val stickerBounds = RectF(
                    anchorX - stickerWidth / 2f,
                    anchorY - stickerHeight / 2f,
                    anchorX + stickerWidth / 2f,
                    anchorY + stickerHeight / 2f
                )
                val savedCanvasState = canvas.save()
                canvas.rotate(layer.rotationDegrees, anchorX, anchorY)
                canvas.drawBitmap(sticker, null, stickerBounds, imagePaint)
                layerBounds.add(stickerBounds)
                if (includeSelection && index == selectedIndex) {
                    canvas.drawRoundRect(stickerBounds, 8f * displayScale, 8f * displayScale, outlinePaint)
                }
                canvas.restoreToCount(savedCanvasState)
                return@forEachIndexed
            }

            textPaint.color = layer.color
            textPaint.typeface = Typeface.create("sans-serif", layer.fontStyle.typefaceStyle)
            textPaint.textAlign = layer.alignment.paintAlign
            textPaint.textSize = layer.sizeSp * displayScale
            applyShadow(layer.shadowStyle, displayScale)
            val lines = layer.text.split('\n')
            val fontMetrics = textPaint.fontMetrics
            val lineHeight = (fontMetrics.descent - fontMetrics.ascent) * 1.12f
            val anchorX = bounds.left + layer.x * bounds.width()
            val centerY = bounds.top + layer.y * bounds.height()
            val firstBaseline = centerY - (lines.size - 1) * lineHeight / 2f -
                (fontMetrics.ascent + fontMetrics.descent) / 2f
            val textBounds = calculateTextBounds(layer, bounds, displayScale)
            val hitBounds = calculateLayerBounds(layer, bounds, displayScale)
            val savedCanvasState = canvas.save()
            canvas.rotate(layer.rotationDegrees, anchorX, centerY)

            layer.backgroundStyle.color?.let { backgroundColor ->
                backgroundPaint.color = backgroundColor
                val cornerRadius = minOf(12f * displayScale, textBounds.height() / 2f)
                canvas.drawRoundRect(textBounds, cornerRadius, cornerRadius, backgroundPaint)
            }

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

            layerBounds.add(hitBounds)
            if (includeSelection && index == selectedIndex) {
                canvas.drawRoundRect(hitBounds, 8f * displayScale, 8f * displayScale, outlinePaint)
            }
            canvas.restoreToCount(savedCanvasState)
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

    private fun calculateTextBounds(layer: CaptionLayer, bounds: RectF, displayScale: Float): RectF {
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

    private fun calculateLayerBounds(layer: CaptionLayer, bounds: RectF, displayScale: Float): RectF {
        layer.stickerBitmap?.let { sticker ->
            val maxSide = layer.sizeSp * displayScale
            val aspect = sticker.width.toFloat() / sticker.height.coerceAtLeast(1)
            val stickerWidth = if (aspect >= 1f) maxSide else maxSide * aspect
            val stickerHeight = if (aspect >= 1f) maxSide / aspect else maxSide
            val anchorX = bounds.left + layer.x * bounds.width()
            val anchorY = bounds.top + layer.y * bounds.height()
            return RectF(
                anchorX - stickerWidth / 2f,
                anchorY - stickerHeight / 2f,
                anchorX + stickerWidth / 2f,
                anchorY + stickerHeight / 2f
            )
        }
        val textBounds = calculateTextBounds(layer, bounds, displayScale)
        val style = layer.shadowStyle
        val blurOutset = style.radiusSp * displayScale * 2f
        val shadowDx = style.dxSp * displayScale
        val shadowDy = style.dySp * displayScale
        return RectF(
            textBounds.left + minOf(0f, shadowDx) - blurOutset,
            textBounds.top + minOf(0f, shadowDy) - blurOutset,
            textBounds.right + maxOf(0f, shadowDx) + blurOutset,
            textBounds.bottom + maxOf(0f, shadowDy) + blurOutset
        )
    }

    private fun applyShadow(style: CaptionShadowStyle, displayScale: Float) {
        if (style == CaptionShadowStyle.OFF) {
            textPaint.clearShadowLayer()
            return
        }
        textPaint.setShadowLayer(
            style.radiusSp * displayScale,
            style.dxSp * displayScale,
            style.dySp * displayScale,
            style.color
        )
    }

    private fun hitTestLayer(index: Int, x: Float, y: Float): Boolean {
        val layer = layers[index]
        val anchorX = imageBounds.left + layer.x * imageBounds.width()
        val anchorY = imageBounds.top + layer.y * imageBounds.height()
        val radians = Math.toRadians(layer.rotationDegrees.toDouble())
        val cosine = cos(radians).toFloat()
        val sine = sin(radians).toFloat()
        val deltaX = x - anchorX
        val deltaY = y - anchorY
        val localX = anchorX + deltaX * cosine + deltaY * sine
        val localY = anchorY - deltaX * sine + deltaY * cosine
        return layerBounds[index].contains(localX, localY)
    }

    private fun calculateRotatedBounds(
        layer: CaptionLayer,
        unrotatedBounds: RectF,
        anchorX: Float,
        anchorY: Float
    ): RectF {
        if (layer.rotationDegrees % 360f == 0f) return RectF(unrotatedBounds)

        val radians = Math.toRadians(layer.rotationDegrees.toDouble())
        val cosine = cos(radians).toFloat()
        val sine = sin(radians).toFloat()
        val corners = arrayOf(
            floatArrayOf(unrotatedBounds.left, unrotatedBounds.top),
            floatArrayOf(unrotatedBounds.right, unrotatedBounds.top),
            floatArrayOf(unrotatedBounds.right, unrotatedBounds.bottom),
            floatArrayOf(unrotatedBounds.left, unrotatedBounds.bottom)
        )
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (corner in corners) {
            val deltaX = corner[0] - anchorX
            val deltaY = corner[1] - anchorY
            val rotatedX = anchorX + deltaX * cosine - deltaY * sine
            val rotatedY = anchorY + deltaX * sine + deltaY * cosine
            minX = minOf(minX, rotatedX)
            maxX = maxOf(maxX, rotatedX)
            minY = minOf(minY, rotatedY)
            maxY = maxOf(maxY, rotatedY)
        }
        return RectF(minX, minY, maxX, maxY)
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
