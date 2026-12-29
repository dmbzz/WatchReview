package com.watchreview.app.ui

import android.content.Context
import android.graphics.Matrix
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.appcompat.widget.AppCompatImageView

class ZoomImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val imgMatrix = Matrix()
    private var currentScale = 1f
    private val minScale = 1f
    private val maxScale = 4f
    private var baseFitScale = 1f

    private var lastX = 0f
    private var lastY = 0f
    private var isDragging = false

    private val matrixValues = FloatArray(9)

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val factor = detector.scaleFactor
                val target = (currentScale * factor).coerceIn(minScale, maxScale)
                val applied = target / currentScale
                currentScale = target
                imgMatrix.postScale(applied, applied, detector.focusX, detector.focusY)
                fixTranslation()
                imageMatrix = imgMatrix
                return true
            }
        }
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (currentScale > 1.2f) {
                    resetFit()
                } else {
                    val target = 2.4f
                    val applied = target / currentScale
                    currentScale = target
                    imgMatrix.postScale(applied, applied, e.x, e.y)
                    fixTranslation()
                    imageMatrix = imgMatrix
                }
                return true
            }
        }
    )

    init {
        scaleType = ScaleType.MATRIX
    }

    override fun setImageDrawable(drawable: Drawable?) {
        super.setImageDrawable(drawable)
        post { resetFit() }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        resetFit()
    }

    private fun resetFit() {
        val d = drawable ?: return
        val vw = width.toFloat()
        val vh = height.toFloat()
        if (vw <= 0f || vh <= 0f) return
        val dw = d.intrinsicWidth.toFloat()
        val dh = d.intrinsicHeight.toFloat()
        if (dw <= 0f || dh <= 0f) return

        // Fit inside circular safe area with slight margin
        val pad = 0.88f
        baseFitScale = minOf(vw * pad / dw, vh * pad / dh)
        currentScale = 1f
        imgMatrix.reset()
        imgMatrix.postScale(baseFitScale, baseFitScale)
        val dx = (vw - dw * baseFitScale) / 2f
        val dy = (vh - dh * baseFitScale) / 2f
        imgMatrix.postTranslate(dx, dy)
        imageMatrix = imgMatrix
    }

    private fun fixTranslation() {
        val d = drawable ?: return
        val vw = width.toFloat()
        val vh = height.toFloat()
        val dw = d.intrinsicWidth * baseFitScale * currentScale
        val dh = d.intrinsicHeight * baseFitScale * currentScale

        imgMatrix.getValues(matrixValues)
        var tx = matrixValues[Matrix.MTRANS_X]
        var ty = matrixValues[Matrix.MTRANS_Y]

        val minTx = minOf(0f, vw - dw)
        tx = if (dw < vw) (vw - dw) / 2f else tx.coerceIn(minTx, 0f)

        val minTy = minOf(0f, vh - dh)
        ty = if (dh < vh) (vh - dh) / 2f else ty.coerceIn(minTy, 0f)

        imgMatrix.postTranslate(tx - matrixValues[Matrix.MTRANS_X], ty - matrixValues[Matrix.MTRANS_Y])
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                isDragging = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDragging && !scaleDetector.isInProgress && currentScale > 1.01f) {
                    val dx = event.x - lastX
                    val dy = event.y - lastY
                    imgMatrix.postTranslate(dx, dy)
                    fixTranslation()
                    imageMatrix = imgMatrix
                }
                lastX = event.x
                lastY = event.y
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
            }
        }
        return true
    }
}
