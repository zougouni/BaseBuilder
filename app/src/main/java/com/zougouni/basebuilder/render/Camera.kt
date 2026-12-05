package com.zougouni.basebuilder.render

data class Ray(val origin: FloatArray, val dir: FloatArray)

class Camera {
    @Volatile var target = floatArrayOf(4.5f, 0f, 4.5f)
    @Volatile var yaw = 45f
    @Volatile var pitch = 40f
    @Volatile var distance = 35f
    @Volatile var fov = 55f
    @Volatile var twoD = false

    fun eye(): FloatArray {
        val p = if (twoD) 89.9f else pitch
        val yr = Math.toRadians(yaw.toDouble())
        val pr = Math.toRadians(p.toDouble())
        val cp = kotlin.math.cos(pr).toFloat()
        return floatArrayOf(
            target[0] + distance * cp * kotlin.math.sin(yr).toFloat(),
            target[1] + distance * kotlin.math.sin(pr).toFloat(),
            target[2] + distance * cp * kotlin.math.cos(yr).toFloat()
        )
    }

    fun viewMatrix(): FloatArray {
        val up = if (twoD) floatArrayOf(0f, 0f, -1f) else floatArrayOf(0f, 1f, 0f)
        return Mat4.lookAt(eye(), target, up)
    }

    fun projection(aspect: Float): FloatArray = Mat4.perspective(fov, aspect, 0.5f, 500f)

    fun vp(aspect: Float): FloatArray = Mat4.multiply(projection(aspect), viewMatrix())

    fun rayFromScreen(px: Float, py: Float, w: Int, h: Int): Ray {
        val aspect = w.toFloat() / h.coerceAtLeast(1)
        val ndcX = (px / w) * 2f - 1f
        val ndcY = 1f - (py / h) * 2f
        val inv = Mat4.invert(vp(aspect))
            ?: return Ray(floatArrayOf(target[0], 10f, target[2]), floatArrayOf(0f, -1f, 0f))
        val a = Mat4.transformPoint(inv, ndcX, ndcY, -1f)
        val b = Mat4.transformPoint(inv, ndcX, ndcY, 1f)
        return Ray(a, Mat4.normalize(Mat4.sub(b, a)))
    }

    fun orbitBy(dxPx: Float, dyPx: Float) {
        if (twoD) return
        yaw += dxPx * 0.35f
        pitch = (pitch - dyPx * 0.30f).coerceIn(-89f, 89f)
    }

    fun panBy(dxPx: Float, dyPx: Float, w: Int, h: Int) {
        val scale = 2f * distance * kotlin.math.tan(Math.toRadians(fov.toDouble()) / 2.0).toFloat() / h.coerceAtLeast(1)
        val eye = eye()
        val fwd = Mat4.normalize(Mat4.sub(target, eye))
        val right = if (twoD) floatArrayOf(1f, 0f, 0f) else Mat4.normalize(Mat4.cross(fwd, floatArrayOf(0f, 1f, 0f)))
        val up2 = if (twoD) floatArrayOf(0f, 0f, -1f) else Mat4.cross(right, fwd)
        target = floatArrayOf(
            target[0] - right[0] * dxPx * scale + up2[0] * dyPx * scale,
            target[1] - right[1] * dxPx * scale + up2[1] * dyPx * scale,
            target[2] - right[2] * dxPx * scale + up2[2] * dyPx * scale
        )
    }

    fun zoomBy(factor: Float) {
        distance = (distance * factor).coerceIn(4f, 250f)
    }
}
