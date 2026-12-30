package com.nitish.picsartclone

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.abs
import kotlin.math.roundToInt

class CropActivity : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private lateinit var cropOverlay: CropOverlayView
    private lateinit var btnPresetFree: Button
    private lateinit var btnPresetSquare: Button
    private lateinit var btnPresetFourThree: Button
    private lateinit var btnPresetThreeFour: Button
    private lateinit var btnPresetSixteenNine: Button
    private var currentBitmap: Bitmap? = null
    private var selectedAspect: Float? = null

    private val saveImageLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) saveBitmap(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_crop)

        imageView = findViewById(R.id.cropImageView)
        cropOverlay = findViewById(R.id.cropOverlay)
        val btnRotate = findViewById<Button>(R.id.btnRotate)
        val btnCrop = findViewById<Button>(R.id.btnCrop)
        val btnSave = findViewById<Button>(R.id.btnSave)
        val btnFlipHorizontal = findViewById<Button>(R.id.btnFlipHorizontal)
        val btnFlipVertical = findViewById<Button>(R.id.btnFlipVertical)
        btnPresetFree = findViewById(R.id.btnPresetFree)
        btnPresetSquare = findViewById(R.id.btnPresetSquare)
        btnPresetFourThree = findViewById(R.id.btnPresetFourThree)
        btnPresetThreeFour = findViewById(R.id.btnPresetThreeFour)
        btnPresetSixteenNine = findViewById(R.id.btnPresetSixteenNine)

        val uriString = intent.getStringExtra(EXTRA_IMAGE_URI)
        val uri = uriString?.let { Uri.parse(it) }
        uri?.let { loadBitmap(it) }

        btnRotate.setOnClickListener { rotateCurrentBitmap() }
        btnFlipHorizontal.setOnClickListener { flipCurrentBitmap(horizontal = true) }
        btnFlipVertical.setOnClickListener { flipCurrentBitmap(horizontal = false) }

        btnPresetFree.setOnClickListener { selectAspect(null, btnPresetFree) }
        btnPresetSquare.setOnClickListener { selectAspect(1f, btnPresetSquare) }
        btnPresetFourThree.setOnClickListener { selectAspect(4f / 3f, btnPresetFourThree) }
        btnPresetThreeFour.setOnClickListener { selectAspect(3f / 4f, btnPresetThreeFour) }
        btnPresetSixteenNine.setOnClickListener { selectAspect(16f / 9f, btnPresetSixteenNine) }
        updatePresetHighlight()

        btnCrop.setOnClickListener { cropToSelection() }

        btnSave.setOnClickListener {
            if (currentBitmap == null) {
                Toast.makeText(this, "No image is available to save", Toast.LENGTH_SHORT).show()
            } else {
                saveImageLauncher.launch("pixieedit-crop.png")
            }
        }
    }

    private fun selectAspect(aspect: Float?, selectedButton: Button) {
        selectedAspect = aspect
        cropOverlay.setAspectRatio(aspect)
        updatePresetHighlight()
        if (currentBitmap != null) {
            val label = if (aspect == null) "Freeform" else "Aspect ratio set"
            Toast.makeText(this, "$label. Drag corners to resize, drag inside to move.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updatePresetHighlight() {
        val buttons = listOf(
            btnPresetFree to null,
            btnPresetSquare to 1f,
            btnPresetFourThree to 4f / 3f,
            btnPresetThreeFour to 3f / 4f,
            btnPresetSixteenNine to 16f / 9f
        )
        buttons.forEach { (button, aspect) ->
            button.isSelected = aspect == selectedAspect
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
            cropOverlay.setBitmapSize(bmp.width, bmp.height)
            cropOverlay.setAspectRatio(selectedAspect)
        } catch (_: Exception) {
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun rotateCurrentBitmap() {
        currentBitmap?.let { bmp ->
            try {
                val matrix = Matrix().apply { postRotate(90f) }
                replaceBitmapWithTransform(bmp, matrix, "Could not rotate image")
            } catch (_: Exception) {
                Toast.makeText(this, "Could not rotate image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun flipCurrentBitmap(horizontal: Boolean) {
        currentBitmap?.let { bmp ->
            val matrix = Matrix().apply {
                if (horizontal) {
                    setScale(-1f, 1f, bmp.width / 2f, bmp.height / 2f)
                } else {
                    setScale(1f, -1f, bmp.width / 2f, bmp.height / 2f)
                }
            }
            replaceBitmapWithTransform(
                bmp,
                matrix,
                if (horizontal) "Could not flip image horizontally" else "Could not flip image vertically"
            )
        }
    }

    private fun replaceBitmapWithTransform(source: Bitmap, matrix: Matrix, errorMessage: String) {
        try {
            val transformed = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
            currentBitmap = transformed
            imageView.setImageBitmap(transformed)
            cropOverlay.setBitmapSize(transformed.width, transformed.height)
            if (transformed !== source && !source.isRecycled) source.recycle()
        } catch (_: Exception) {
            Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show()
        }
    }

    private fun cropToSelection() {
        val bmp = currentBitmap ?: return
        val cropRect = cropOverlay.cropRectInBitmap(bmp.width, bmp.height)
        if (cropRect == null || cropRect.width() <= 0 || cropRect.height() <= 0) {
            Toast.makeText(this, "Adjust the crop area first", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val cropped = Bitmap.createBitmap(bmp, cropRect.left, cropRect.top, cropRect.width(), cropRect.height())
            if (cropped !== bmp) {
                currentBitmap = cropped
                imageView.setImageBitmap(cropped)
                cropOverlay.setBitmapSize(cropped.width, cropped.height)
                cropOverlay.setAspectRatio(selectedAspect)
                if (!bmp.isRecycled) bmp.recycle()
                Toast.makeText(this, "Photo cropped", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Photo already matches the crop area", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(this, "Could not crop image", Toast.LENGTH_SHORT).show()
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

class CropOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var bitmapWidth = 0
    private var bitmapHeight = 0
    private val imageRect = RectF()
    private val cropRect = RectF()
    private var aspectRatio: Float? = null
    private var activeMode = MODE_NONE
    private var lastTouchX = 0f
    private var lastTouchY = 0f

    private val density = resources.displayMetrics.density
    private val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(140, 0, 0, 0)
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(90, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val minSize: Float get() = 48f * density
    private val handleRadius: Float get() = 24f * density

    fun setBitmapSize(width: Int, height: Int) {
        bitmapWidth = width
        bitmapHeight = height
        updateImageRect()
        resetCropRect()
        invalidate()
    }

    fun setAspectRatio(aspect: Float?) {
        aspectRatio = aspect
        if (imageRect.width() > 0f) {
            resetCropRect()
            invalidate()
        }
    }

    private fun updateImageRect() {
        if (bitmapWidth <= 0 || bitmapHeight <= 0 || width <= 0 || height <= 0) {
            imageRect.setEmpty()
            return
        }
        val scale = minOf(width.toFloat() / bitmapWidth, height.toFloat() / bitmapHeight)
        val fittedWidth = bitmapWidth * scale
        val fittedHeight = bitmapHeight * scale
        val left = (width - fittedWidth) / 2f
        val top = (height - fittedHeight) / 2f
        imageRect.set(left, top, left + fittedWidth, top + fittedHeight)
    }

    private fun resetCropRect() {
        if (imageRect.isEmpty) {
            cropRect.setEmpty()
            return
        }
        val ratio = aspectRatio
        if (ratio == null) {
            // Freeform: start with a centered rectangle covering most of the image.
            val w = imageRect.width() * 0.8f
            val h = imageRect.height() * 0.8f
            cropRect.set(
                imageRect.centerX() - w / 2f,
                imageRect.centerY() - h / 2f,
                imageRect.centerX() + w / 2f,
                imageRect.centerY() + h / 2f
            )
        } else {
            var w = imageRect.width() * 0.85f
            var h = w / ratio
            if (h > imageRect.height() * 0.85f) {
                h = imageRect.height() * 0.85f
                w = h * ratio
            }
            cropRect.set(
                imageRect.centerX() - w / 2f,
                imageRect.centerY() - h / 2f,
                imageRect.centerX() + w / 2f,
                imageRect.centerY() + h / 2f
            )
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateImageRect()
        if (cropRect.isEmpty || !imageRect.contains(cropRect)) {
            resetCropRect()
        }
    }

    fun cropRectInBitmap(sourceWidth: Int, sourceHeight: Int): Rect? {
        if (imageRect.isEmpty || cropRect.isEmpty || sourceWidth <= 0 || sourceHeight <= 0) return null
        val scaleX = sourceWidth / imageRect.width()
        val scaleY = sourceHeight / imageRect.height()
        val left = ((cropRect.left - imageRect.left) * scaleX).roundToInt().coerceIn(0, sourceWidth - 1)
        val top = ((cropRect.top - imageRect.top) * scaleY).roundToInt().coerceIn(0, sourceHeight - 1)
        val right = ((cropRect.right - imageRect.left) * scaleX).roundToInt().coerceIn(left + 1, sourceWidth)
        val bottom = ((cropRect.bottom - imageRect.top) * scaleY).roundToInt().coerceIn(top + 1, sourceHeight)
        return Rect(left, top, right, bottom)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (imageRect.isEmpty || cropRect.isEmpty) return

        // Darken the area outside the crop selection.
        canvas.drawRect(0f, 0f, width.toFloat(), cropRect.top, shadePaint)
        canvas.drawRect(0f, cropRect.bottom, width.toFloat(), height.toFloat(), shadePaint)
        canvas.drawRect(0f, cropRect.top, cropRect.left, cropRect.bottom, shadePaint)
        canvas.drawRect(cropRect.right, cropRect.top, width.toFloat(), cropRect.bottom, shadePaint)

        // Rule-of-thirds grid.
        val thirdW = cropRect.width() / 3f
        val thirdH = cropRect.height() / 3f
        canvas.drawLine(cropRect.left + thirdW, cropRect.top, cropRect.left + thirdW, cropRect.bottom, gridPaint)
        canvas.drawLine(cropRect.left + thirdW * 2, cropRect.top, cropRect.left + thirdW * 2, cropRect.bottom, gridPaint)
        canvas.drawLine(cropRect.left, cropRect.top + thirdH, cropRect.right, cropRect.top + thirdH, gridPaint)
        canvas.drawLine(cropRect.left, cropRect.top + thirdH * 2, cropRect.right, cropRect.top + thirdH * 2, gridPaint)

        canvas.drawRect(cropRect, borderPaint)
        val r = 7f * density
        canvas.drawCircle(cropRect.left, cropRect.top, r, handlePaint)
        canvas.drawCircle(cropRect.right, cropRect.top, r, handlePaint)
        canvas.drawCircle(cropRect.right, cropRect.bottom, r, handlePaint)
        canvas.drawCircle(cropRect.left, cropRect.bottom, r, handlePaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (imageRect.isEmpty || cropRect.isEmpty) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activeMode = detectMode(event.x, event.y)
                lastTouchX = event.x
                lastTouchY = event.y
                parent?.requestDisallowInterceptTouchEvent(activeMode != MODE_NONE)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (activeMode == MODE_NONE) return true
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                lastTouchX = event.x
                lastTouchY = event.y
                when (activeMode) {
                    MODE_MOVE -> moveCropRect(dx, dy)
                    MODE_TOP_LEFT -> resizeCorner(0, event.x, event.y)
                    MODE_TOP_RIGHT -> resizeCorner(1, event.x, event.y)
                    MODE_BOTTOM_RIGHT -> resizeCorner(2, event.x, event.y)
                    MODE_BOTTOM_LEFT -> resizeCorner(3, event.x, event.y)
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                activeMode = MODE_NONE
                parent?.requestDisallowInterceptTouchEvent(false)
                if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun detectMode(x: Float, y: Float): Int {
        if (distance(x, y, cropRect.left, cropRect.top) <= handleRadius) return MODE_TOP_LEFT
        if (distance(x, y, cropRect.right, cropRect.top) <= handleRadius) return MODE_TOP_RIGHT
        if (distance(x, y, cropRect.right, cropRect.bottom) <= handleRadius) return MODE_BOTTOM_RIGHT
        if (distance(x, y, cropRect.left, cropRect.bottom) <= handleRadius) return MODE_BOTTOM_LEFT
        if (cropRect.contains(x, y)) return MODE_MOVE
        return MODE_NONE
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    private fun moveCropRect(dx: Float, dy: Float) {
        val moveX = dx.coerceIn(imageRect.left - cropRect.left, imageRect.right - cropRect.right)
        val moveY = dy.coerceIn(imageRect.top - cropRect.top, imageRect.bottom - cropRect.bottom)
        cropRect.offset(moveX, moveY)
    }

    private fun resizeCorner(corner: Int, touchX: Float, touchY: Float) {
        val (anchorX, anchorY, defaultX, defaultY) = when (corner) {
            0 -> Quad(cropRect.right, cropRect.bottom, cropRect.left, cropRect.top)
            1 -> Quad(cropRect.left, cropRect.bottom, cropRect.right, cropRect.top)
            2 -> Quad(cropRect.left, cropRect.top, cropRect.right, cropRect.bottom)
            else -> Quad(cropRect.right, cropRect.top, cropRect.left, cropRect.bottom)
        }
        var targetX = touchX.coerceIn(imageRect.left, imageRect.right)
        var targetY = touchY.coerceIn(imageRect.top, imageRect.bottom)
        val ratio = aspectRatio
        if (ratio == null) {
            targetX = keepMinDistance(targetX, anchorX, imageRect.left, imageRect.right, defaultX)
            targetY = keepMinDistance(targetY, anchorY, imageRect.top, imageRect.bottom, defaultY)
        } else {
            val signX = if (targetX >= anchorX) 1f else -1f
            val signY = if (targetY >= anchorY) 1f else -1f
            var w = abs(targetX - anchorX)
            var h = abs(targetY - anchorY)
            if (w / ratio > h) h = w / ratio else w = h * ratio
            val maxW = if (signX > 0) imageRect.right - anchorX else anchorX - imageRect.left
            val maxH = if (signY > 0) imageRect.bottom - anchorY else anchorY - imageRect.top
            if (w > maxW) {
                w = maxW
                h = w / ratio
            }
            if (h > maxH) {
                h = maxH
                w = h * ratio
            }
            if (w < minSize) {
                w = minSize
                h = w / ratio
            }
            if (h < minSize) {
                h = minSize
                w = h * ratio
            }
            targetX = anchorX + signX * w
            targetY = anchorY + signY * h
            targetX = targetX.coerceIn(imageRect.left, imageRect.right)
            targetY = targetY.coerceIn(imageRect.top, imageRect.bottom)
        }
        val left = minOf(anchorX, targetX)
        val right = maxOf(anchorX, targetX)
        val top = minOf(anchorY, targetY)
        val bottom = maxOf(anchorY, targetY)
        cropRect.set(left, top, right, bottom)
    }

    private fun keepMinDistance(target: Float, anchor: Float, minBound: Float, maxBound: Float, fallback: Float): Float {
        return if (abs(target - anchor) < minSize) {
            val direction = if (target >= anchor) 1f else -1f
            (anchor + direction * minSize).coerceIn(minBound, maxBound)
        } else {
            target
        }
    }

    private data class Quad(val anchorX: Float, val anchorY: Float, val defaultX: Float, val defaultY: Float)

    companion object {
        private const val MODE_NONE = 0
        private const val MODE_MOVE = 1
        private const val MODE_TOP_LEFT = 2
        private const val MODE_TOP_RIGHT = 3
        private const val MODE_BOTTOM_RIGHT = 4
        private const val MODE_BOTTOM_LEFT = 5
    }
}
