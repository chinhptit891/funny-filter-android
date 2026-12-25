package com.titanbbl.funny.face.filter.game.ui.component.filter_activity.draw.viewmodel

import android.graphics.PointF
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class HandDetectViewModel : ViewModel() {
    private val _currentPoint = MutableLiveData<PointF>()
    val currentPoint: LiveData<PointF> = _currentPoint

    private val _isDrawing = MutableLiveData<Boolean>()
    val isDrawing: LiveData<Boolean> = _isDrawing

    private val _drawingMode = MutableLiveData<Boolean>()
    val drawingMode: LiveData<Boolean> = _drawingMode

    private val _shouldClearDrawing = MutableLiveData<Boolean>()
    val shouldClearDrawing: LiveData<Boolean> = _shouldClearDrawing

    private val _isHandOpen = MutableLiveData<Boolean>()
    val isHandOpen: LiveData<Boolean> = _isHandOpen

    private var lastUpdateTime = 0L
    private val updateThreshold = 16L
    private var lastX = 0f
    private var lastY = 0f
    private val minMoveDistance = 2f

    init {
        _drawingMode.value = false
        _isDrawing.value = false
        _isHandOpen.value = true
    }

    fun updateHandPosition(x: Float, y: Float, isHandOpen: Boolean) {
        val currentTime = System.currentTimeMillis()

        if (currentTime - lastUpdateTime < updateThreshold) {
            return
        }

        if (lastX != 0f && lastY != 0f) {
            val dx = Math.abs(x - lastX)
            val dy = Math.abs(y - lastY)

            if (dx < minMoveDistance && dy < minMoveDistance) {
                return
            }
        }

        lastUpdateTime = currentTime
        lastX = x
        lastY = y
        _currentPoint.value = PointF(x, y)
        _isHandOpen.value = isHandOpen
    }

    fun setDrawing(drawing: Boolean) {
        if (_isDrawing.value != drawing) {
            _isDrawing.value = drawing
        }
    }

    fun toggleDrawingMode() {
        _drawingMode.value = _drawingMode.value?.not() ?: true
    }

    fun clearDrawing() {
        _shouldClearDrawing.value = true
    }

    fun clearDrawingComplete() {
        _shouldClearDrawing.value = false
    }
}
