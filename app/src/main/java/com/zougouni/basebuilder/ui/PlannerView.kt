package com.zougouni.basebuilder.ui

import android.content.Context
import android.opengl.GLSurfaceView
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import com.zougouni.basebuilder.render.WorldRenderer
import kotlin.math.abs
import kotlin.math.hypot

class PlannerView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    GLSurfaceView(context, attrs) {

    lateinit var controller: Controller
    private lateinit var renderer: WorldRenderer

    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var moved = false
    private var pinchDist = 0f
    private var midX = 0f
    private var midY = 0f

    init {
        setEGLContextClientVersion(3)
        preserveEGLContextOnPause = true
    }

    fun attach(c: Controller) {
        controller = c
        renderer = WorldRenderer(c)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun invalidateMesh() {
        if (::renderer.isInitialized) renderer.meshDirty = true
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x
                downY = e.y
                downTime = SystemClock.uptimeMillis()
                moved = false
                pinchDist = 0f
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (e.pointerCount == 2) {
                    pinchDist = hypot(e.getX(0) - e.getX(1), e.getY(0) - e.getY(1))
                    midX = (e.getX(0) + e.getX(1)) / 2f
                    midY = (e.getY(0) + e.getY(1)) / 2f
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (e.pointerCount >= 2) {
                    val d = hypot(e.getX(0) - e.getX(1), e.getY(0) - e.getY(1))
                    val mx = (e.getX(0) + e.getX(1)) / 2f
                    val my = (e.getY(0) + e.getY(1)) / 2f
                    if (pinchDist > 0f) controller.camera.zoomBy(pinchDist / d)
                    controller.camera.panBy(mx - midX, my - midY, width, height)
                    pinchDist = d
                    midX = mx
                    midY = my
                    moved = true
                } else {
                    val dx = e.x - downX
                    val dy = e.y - downY
                    if (abs(dx) + abs(dy) > 24f) {
                        if (controller.camera.twoD) controller.camera.panBy(dx, dy, width, height)
                        else controller.camera.orbitBy(dx, dy)
                        downX = e.x
                        downY = e.y
                        moved = true
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                if (!moved && SystemClock.uptimeMillis() - downTime < 400L) {
                    onTap(e.x, e.y)
                }
            }
        }
        if (::controller.isInitialized && controller.tool == Tool.PLACE) {
            controller.updateGhost(controller.camera.rayFromScreen(e.getX(0), e.getY(0), width, height))
            invalidateMesh()
        }
        return true
    }

    private fun onTap(x: Float, y: Float) {
        val ray = controller.camera.rayFromScreen(x, y, width, height)
        controller.onTap(ray)
        invalidateMesh()
    }
}
