package com.example.game.engine

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent

class HaftKhanGLSurfaceView(
    context: Context,
    val renderer: HaftKhanRenderer,
    private val onCameraSwipe: (dx: Float, dy: Float) -> Unit
) : GLSurfaceView(context) {

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var trackingSwipe = false

    init {
        setEGLContextClientVersion(3)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                trackingSwipe = true
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (trackingSwipe) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    lastTouchX = event.x
                    lastTouchY = event.y
                    onCameraSwipe(dx, dy)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                trackingSwipe = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
