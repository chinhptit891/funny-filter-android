package com.titanbbl.funny.face.filter.game.ui.component.filter_activity.draw.view

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.sqrt

class DrawingViewHandDetect @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        color = Color.GREEN
        strokeWidth = 12f
    }

    private val fingerPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        color = Color.YELLOW
        alpha = 220
    }

    private val fingerOutlinePaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.RED
        alpha = 255
    }

    private val fingerClosedPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        color = Color.BLUE
        alpha = 220
    }

    private val fingerClosedOutlinePaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.CYAN
        alpha = 255
    }

    private var currentPoint: PointF? = null
    private var lastPoint: PointF? = null

    private var isCurrentlyDrawing = true

    private var targetX = 0f
    private var targetY = 0f
    private var smoothingFactor = 0.3f

    private var fingerIndicatorRadius = 30f

    private val paths = mutableListOf<Path>()
    private val pathPoints = mutableListOf<MutableList<PointF>>()

    private var currentPath = Path()
    private var currentPathPoints = mutableListOf<PointF>()

    private val newPathMarkers = mutableListOf<Int>()

    private var animationProgress = 0f
    private var isAnimating = false

    fun updateDrawing(point: PointF?, isDrawing: Boolean) {
        if (point == null) return

        val startNewPath = !isCurrentlyDrawing && isDrawing

        isCurrentlyDrawing = isDrawing

        if (currentPoint == null) {
            currentPoint = point
            targetX = point.x
            targetY = point.y
        } else {
            targetX = point.x
            targetY = point.y

            val smoothX = currentPoint!!.x + (targetX - currentPoint!!.x) * smoothingFactor
            val smoothY = currentPoint!!.y + (targetY - currentPoint!!.y) * smoothingFactor

            currentPoint = PointF(smoothX, smoothY)
        }

        if (isDrawing) {

            if (startNewPath) {
                if (currentPathPoints.isNotEmpty()) {

                    paths.add(Path(currentPath))
                    pathPoints.add(ArrayList(currentPathPoints))

                    currentPath = Path()
                    currentPathPoints = mutableListOf()
                }

                currentPath.moveTo(currentPoint!!.x, currentPoint!!.y)
                currentPathPoints.add(PointF(currentPoint!!.x, currentPoint!!.y))
                lastPoint = currentPoint
            }

            else if (currentPathPoints.isEmpty() || lastPoint == null || lastPoint!!.distanceTo(currentPoint!!) > MIN_DISTANCE) {
                if (currentPathPoints.isEmpty()) {
                    currentPath.moveTo(currentPoint!!.x, currentPoint!!.y)
                } else {
                    currentPath.lineTo(currentPoint!!.x, currentPoint!!.y)
                }

                currentPathPoints.add(PointF(currentPoint!!.x, currentPoint!!.y))
                lastPoint = currentPoint
            }
        }

        invalidate()
    }

    fun clearDrawing() {
        paths.clear()
        pathPoints.clear()
        currentPath = Path()
        currentPathPoints.clear()
        lastPoint = null
        invalidate()
    }

    fun setDrawingColor(color: Int) {
        paint.color = color
        invalidate()
    }

    fun setStrokeWidth(width: Float) {
        paint.strokeWidth = width
        invalidate()
    }

    fun getDrawingBitmap(): Bitmap? {
        if (width <= 0 || height <= 0) return null

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(Color.TRANSPARENT)

        for (path in paths) {
            canvas.drawPath(path, paint)
        }

        canvas.drawPath(currentPath, paint)

        return bitmap
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        for (path in paths) {
            canvas.drawPath(path, paint)
        }

        canvas.drawPath(currentPath, paint)

        currentPoint?.let { point ->

            val fillPaint = if (isCurrentlyDrawing) fingerPaint else fingerClosedPaint
            val outlinePaint = if (isCurrentlyDrawing) fingerOutlinePaint else fingerClosedOutlinePaint

            val radius = fingerIndicatorRadius * (1f + animationProgress * 0.2f)
            canvas.drawCircle(point.x, point.y, radius, fillPaint)
            canvas.drawCircle(point.x, point.y, radius, outlinePaint)

            val centerPaint = Paint().apply {
                isAntiAlias = true
                style = Paint.Style.FILL
                color = if (isCurrentlyDrawing) Color.RED else Color.WHITE
            }
            canvas.drawCircle(point.x, point.y, 5f, centerPaint)
        }
    }

    private fun PointF.distanceTo(other: PointF): Float {
        val dx = x - other.x
        val dy = y - other.y
        return sqrt(dx * dx + dy * dy)
    }

    companion object {
        private const val MIN_DISTANCE = 5f
    }
}
