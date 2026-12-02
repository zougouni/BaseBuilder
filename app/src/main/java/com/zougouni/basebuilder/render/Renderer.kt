package com.zougouni.basebuilder.render

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import com.zougouni.basebuilder.model.PieceKind
import com.zougouni.basebuilder.ui.Controller
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class WorldRenderer(private val controller: Controller) : GLSurfaceView.Renderer {

    private var program = 0
    private var uMvp = 0
    private var uLight = 0
    private var meshVbo = 0
    private var gridVbo = 0
    private var meshCount = 0
    private var gridCount = 0
    private var width = 1
    private var height = 1
    var meshDirty = true

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.063f, 0.078f, 0.094f, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        program = createProgram(VS, FS)
        uMvp = GLES30.glGetUniformLocation(program, "uMVP")
        uLight = GLES30.glGetUniformLocation(program, "uLightDir")
        val bufs = IntArray(2)
        GLES30.glGenBuffers(2, bufs, 0)
        meshVbo = bufs[0]
        gridVbo = bufs[1]
        meshDirty = true
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        width = w.coerceAtLeast(1)
        height = h.coerceAtLeast(1)
        GLES30.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        if (meshDirty) {
            rebuild()
            meshDirty = false
        }
        val vp = controller.camera.vp(width.toFloat() / height)
        GLES30.glUseProgram(program)
        GLES30.glUniformMatrix4fv(uMvp, 1, false, vp, 0)
        GLES30.glUniform3f(uLight, 0.5f, 1.0f, 0.35f)
        // maillage des pièces
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, meshVbo)
        bindAttribs()
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, meshCount)
        // grille dessinée par-dessus, sans test de profondeur : visible au travers des sols/murs
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, gridVbo)
        bindAttribs()
        GLES30.glDrawArrays(GLES30.GL_LINES, 0, gridCount)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun bindAttribs() {
        val stride = 40
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 4, GLES30.GL_FLOAT, false, stride, 24)
    }

    private fun upload(vbo: Int, data: FloatArray): Int {
        val buf = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(data).position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, buf, GLES30.GL_DYNAMIC_DRAW)
        return data.size / 10
    }

    private fun deployableColor(kind: PieceKind): FloatArray = when (kind) {
        PieceKind.TC -> floatArrayOf(0.95f, 0.65f, 0.15f)
        PieceKind.BOX_LARGE, PieceKind.BOX_SMALL -> floatArrayOf(0.55f, 0.38f, 0.20f)
        PieceKind.FURNACE -> floatArrayOf(0.45f, 0.45f, 0.48f)
        PieceKind.TURRET -> floatArrayOf(0.30f, 0.50f, 0.35f)
        else -> floatArrayOf(0.70f, 0.55f, 0.30f)
    }

    private fun rebuild() {
        val c = controller
        val b = Meshes.Builder()
        val pathSet = c.raidPath.toHashSet()
        for (p in c.world.pieces) {
            val base = if (p.kind.isDeployable) deployableColor(p.kind) else p.tier.color
            var r = base[0]; var g = base[1]; var bl = base[2]
            if (p == c.selected) {
                r = (r * 1.4f + 0.25f).coerceAtMost(1f)
                g = (g * 1.4f + 0.25f).coerceAtMost(1f)
                bl = (bl * 1.4f + 0.25f).coerceAtMost(1f)
            }
            if (pathSet.contains(p)) {
                r = 1f; g = 0.25f; bl = 0.2f
            }
            var alpha = 1f
            if (c.transparentMode && p.kind.isStructure && p != c.selected) alpha = 0.28f
            val color = floatArrayOf(r, g, bl, alpha)
            for (part in Geometry.partsFor(p)) {
                if (part.prism) b.addPrism(part.box, part.diag, color) else b.addBox(part.box, color)
            }
        }
        val ghost = c.ghost
        if (ghost != null) {
            val col = if (c.ghostValid) floatArrayOf(0.25f, 1f, 0.35f, 0.45f)
                      else floatArrayOf(1f, 0.25f, 0.2f, 0.45f)
            for (part in Geometry.partsFor(ghost)) {
                if (part.prism) b.addPrism(part.box, part.diag, col) else b.addBox(part.box, col)
            }
        }
        meshCount = upload(meshVbo, b.toArray())

        val gb = Meshes.Builder()
        val gcol = floatArrayOf(0.30f, 0.36f, 0.42f, 1f)
        val minX: Int
        val minZ: Int
        val maxX: Int
        val maxZ: Int
        if (c.world.pieces.isNotEmpty()) {
            minX = c.world.pieces.minOf { it.x } - 1
            maxX = c.world.pieces.maxOf { it.x } + 1
            minZ = c.world.pieces.minOf { it.z } - 1
            maxZ = c.world.pieces.maxOf { it.z } + 1
        } else {
            minX = -1; maxX = 2; minZ = -1; maxZ = 2
        }
        val y = 0.02f
        for (i in minX..maxX) {
            val x = i * Geometry.S
            gb.addLine(floatArrayOf(x, y, minZ * Geometry.S), floatArrayOf(x, y, (maxZ + 1) * Geometry.S), gcol)
        }
        for (j in minZ..maxZ) {
            val z = j * Geometry.S
            gb.addLine(floatArrayOf(minX * Geometry.S, y, z), floatArrayOf((maxX + 1) * Geometry.S, y, z), gcol)
        }
        gridCount = upload(gridVbo, gb.toArray())
    }

    private fun createProgram(vsSrc: String, fsSrc: String): Int {
        val vs = loadShader(GLES30.GL_VERTEX_SHADER, vsSrc)
        val fs = loadShader(GLES30.GL_FRAGMENT_SHADER, fsSrc)
        val p = GLES30.glCreateProgram()
        GLES30.glAttachShader(p, vs)
        GLES30.glAttachShader(p, fs)
        GLES30.glLinkProgram(p)
        return p
    }

    private fun loadShader(type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src)
        GLES30.glCompileShader(s)
        return s
    }

    companion object {
        private const val VS = """#version 300 es
            layout(location=0) in vec3 aPos;
            layout(location=1) in vec3 aNormal;
            layout(location=2) in vec4 aColor;
            uniform mat4 uMVP;
            out vec4 vColor;
            out vec3 vNormal;
            void main() {
                vColor = aColor;
                vNormal = aNormal;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """
        private const val FS = """#version 300 es
            precision mediump float;
            in vec4 vColor;
            in vec3 vNormal;
            uniform vec3 uLightDir;
            out vec4 frag;
            void main() {
                vec3 n = normalize(vNormal);
                float d = max(dot(n, normalize(uLightDir)), 0.0);
                vec3 c = vColor.rgb * (0.40 + 0.60 * d);
                frag = vec4(c, vColor.a);
            }
        """
    }
}
