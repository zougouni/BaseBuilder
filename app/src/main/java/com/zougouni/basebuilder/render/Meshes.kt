package com.zougouni.basebuilder.render

object Meshes {

    class Builder {
        private val v = ArrayList<Float>()
        val vertexCount: Int get() = v.size / 10

        private fun vert(px: Float, py: Float, pz: Float, nx: Float, ny: Float, nz: Float, c: FloatArray) {
            v.add(px); v.add(py); v.add(pz)
            v.add(nx); v.add(ny); v.add(nz)
            v.add(c[0]); v.add(c[1]); v.add(c[2]); v.add(c.getOrElse(3) { 1f })
        }

        fun addLine(a: FloatArray, b: FloatArray, c: FloatArray) {
            vert(a[0], a[1], a[2], 0f, 1f, 0f, c)
            vert(b[0], b[1], b[2], 0f, 1f, 0f, c)
        }

        private fun tri(p0: FloatArray, p1: FloatArray, p2: FloatArray, n: FloatArray, c: FloatArray) {
            vert(p0[0], p0[1], p0[2], n[0], n[1], n[2], c)
            vert(p1[0], p1[1], p1[2], n[0], n[1], n[2], c)
            vert(p2[0], p2[1], p2[2], n[0], n[1], n[2], c)
        }

        private fun quad(p0: FloatArray, p1: FloatArray, p2: FloatArray, p3: FloatArray, n: FloatArray, c: FloatArray) {
            tri(p0, p1, p2, n, c)
            tri(p0, p2, p3, n, c)
        }

        fun addBox(b: Box, c: FloatArray) {
            val x0 = b.min[0]; val y0 = b.min[1]; val z0 = b.min[2]
            val x1 = b.max[0]; val y1 = b.max[1]; val z1 = b.max[2]
            fun p(x: Float, y: Float, z: Float) = floatArrayOf(x, y, z)
            quad(p(x1, y0, z0), p(x1, y0, z1), p(x1, y1, z1), p(x1, y1, z0), floatArrayOf(1f, 0f, 0f), c)
            quad(p(x0, y0, z0), p(x0, y1, z0), p(x0, y1, z1), p(x0, y0, z1), floatArrayOf(-1f, 0f, 0f), c)
            quad(p(x0, y1, z0), p(x1, y1, z0), p(x1, y1, z1), p(x0, y1, z1), floatArrayOf(0f, 1f, 0f), c)
            quad(p(x0, y0, z0), p(x0, y0, z1), p(x1, y0, z1), p(x1, y0, z0), floatArrayOf(0f, -1f, 0f), c)
            quad(p(x0, y0, z1), p(x1, y0, z1), p(x1, y1, z1), p(x0, y1, z1), floatArrayOf(0f, 0f, 1f), c)
            quad(p(x0, y0, z0), p(x0, y1, z0), p(x1, y1, z0), p(x1, y0, z0), floatArrayOf(0f, 0f, -1f), c)
        }

        fun addPrism(b: Box, diag: Int, c: FloatArray) {
            val x0 = b.min[0]; val y0 = b.min[1]; val z0 = b.min[2]
            val x1 = b.max[0]; val y1 = b.max[1]; val z1 = b.max[2]
            val a = if (diag == 0) floatArrayOf(x0, z0) else floatArrayOf(x1, z0)
            val bb = if (diag == 0) floatArrayOf(x1, z0) else floatArrayOf(x1, z1)
            val cc = floatArrayOf(x0, z1)
            fun p(q: FloatArray, y: Float) = floatArrayOf(q[0], y, q[1])
            tri(p(a, y0), p(cc, y0), p(bb, y0), floatArrayOf(0f, -1f, 0f), c)
            tri(p(a, y1), p(bb, y1), p(cc, y1), floatArrayOf(0f, 1f, 0f), c)
            side(a, bb, y0, y1, c)
            side(bb, cc, y0, y1, c)
            side(cc, a, y0, y1, c)
        }

        private fun side(q0: FloatArray, q1: FloatArray, y0: Float, y1: Float, c: FloatArray) {
            val e = floatArrayOf(q1[0] - q0[0], 0f, q1[1] - q0[1])
            val n = Mat4.normalize(Mat4.cross(floatArrayOf(0f, 1f, 0f), e))
            quad(
                floatArrayOf(q0[0], y0, q0[1]),
                floatArrayOf(q1[0], y0, q1[1]),
                floatArrayOf(q1[0], y1, q1[1]),
                floatArrayOf(q0[0], y1, q0[1]),
                n, c
            )
        }

        fun toArray(): FloatArray {
            val arr = FloatArray(v.size)
            for (i in v.indices) arr[i] = v[i]
            return arr
        }
    }
}
