package com.zougouni.basebuilder.render

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import com.zougouni.basebuilder.model.PieceKind
import com.zougouni.basebuilder.ui.Controller
import com.zougouni.basebuilder.ui.Tool
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class WorldRenderer(private val controller: Controller) : GLSurfaceView.Renderer {

    private var program = 0
    private var uMvp = 0
    private var uLight = 0
    private var skyProgram = 0
    private var meshVbo = 0
    private var gridVbo = 0
    private var levelGridVbo = 0
    private var skyVbo = 0
    private var meshCount = 0
    private var gridCount = 0
    private var levelGridCount = 0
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
        skyProgram = createProgram(VS_SKY, FS_SKY)
        val bufs = IntArray(4)
        GLES30.glGenBuffers(4, bufs, 0)
        meshVbo = bufs[0]
        gridVbo = bufs[1]
        levelGridVbo = bufs[2]
        skyVbo = bufs[3]
        uploadRaw(skyVbo, floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f))
        meshDirty = true
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        width = w.coerceAtLeast(1)
        height = h.coerceAtLeast(1)
        GLES30.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        // ciel en dégradé plein écran, sans test de profondeur
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glUseProgram(skyProgram)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, skyVbo)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        if (meshDirty) {
            try {
                rebuild()
            } catch (e: Exception) {
                android.util.Log.e("WorldRenderer", "rebuild ignoré (frame sautée)", e)
            }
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
        // grilles dessinées par-dessus, sans test de profondeur : visibles au travers des sols/murs
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, gridVbo)
        bindAttribs()
        GLES30.glDrawArrays(GLES30.GL_LINES, 0, gridCount)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, levelGridVbo)
        bindAttribs()
        GLES30.glDrawArrays(GLES30.GL_LINES, 0, levelGridCount)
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

    private fun uploadRaw(vbo: Int, data: FloatArray) {
        val buf = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(data).position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, buf, GLES30.GL_STATIC_DRAW)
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
        // snapshot immuable publié par le thread UI : aucune itération sur des listes vivantes ici (anti-CME)
        val s = controller.renderState
        val b = Meshes.Builder()
        // sol (herbe) : grande dalle sous la grille
        val ground = 80f
        b.addBox(Box(floatArrayOf(-ground, -0.1f, -ground), floatArrayOf(ground, 0f, ground)), floatArrayOf(0.36f, 0.42f, 0.28f, 1f))
        val pathSet = s.path
        for (p in s.pieces) {
            val base = if (p.kind.isDeployable) deployableColor(p.kind) else p.tier.color
            var r = base[0]; var g = base[1]; var bl = base[2]
            if (p == s.selected) {
                r = (r * 1.4f + 0.25f).coerceAtMost(1f)
                g = (g * 1.4f + 0.25f).coerceAtMost(1f)
                bl = (bl * 1.4f + 0.25f).coerceAtMost(1f)
            }
            if (pathSet.contains(p)) {
                r = 1f; g = 0.25f; bl = 0.2f
            }
            var alpha = 1f
            if (s.transparent && p.kind.isStructure && p != s.selected) alpha = 0.28f
            val color = floatArrayOf(r, g, bl, alpha)
            for (part in Geometry.partsFor(p)) {
                if (part.prism) b.addPrism(part.box, part.diag, color) else b.addBox(part.box, color)
            }
        }
        val ghost = s.ghost
        if (ghost != null) {
            val col = if (s.ghostValid) floatArrayOf(0.30f, 1f, 0.40f, 0.65f)
                      else floatArrayOf(1f, 0.25f, 0.2f, 0.65f)
            for (part in Geometry.partsFor(ghost)) {
                if (part.prism) b.addPrism(part.box, part.diag, col) else b.addBox(part.box, col)
            }
        }
        // Easy Place : marqueurs verts sur tous les emplacements valides
        if (controller.tool == Tool.PLACE) {
            val spotCol = floatArrayOf(0.25f, 1f, 0.35f, 0.40f)
            for (spot in s.spots) {
                val x0 = spot.x * Geometry.S
                val z0 = spot.z * Geometry.S
                val baseY = when {
                    spot.kind.isWall || spot.kind.isStairs -> (spot.level - 1) * Geometry.H
                    spot.level == 0 -> 0f
                    else -> spot.level * Geometry.H
                }
                if (spot.kind.isWall) {
                    val e = spot.edge.coerceIn(0, 3)
                    val box = when (e) {
                        0 -> Box(floatArrayOf(x0, baseY, z0), floatArrayOf(x0 + Geometry.S, baseY + 0.45f, z0 + Geometry.WT))
                        1 -> Box(floatArrayOf(x0 + Geometry.S - Geometry.WT, baseY, z0), floatArrayOf(x0 + Geometry.S, baseY + 0.45f, z0 + Geometry.S))
                        2 -> Box(floatArrayOf(x0, baseY, z0 + Geometry.S - Geometry.WT), floatArrayOf(x0 + Geometry.S, baseY + 0.45f, z0 + Geometry.S))
                        else -> Box(floatArrayOf(x0, baseY, z0), floatArrayOf(x0 + Geometry.WT, baseY + 0.45f, z0 + Geometry.S))
                    }
                    b.addBox(box, spotCol)
                } else if (spot.kind.isTriangle) {
                    b.addPrism(Box(floatArrayOf(x0, baseY, z0), floatArrayOf(x0 + Geometry.S, baseY + 0.18f, z0 + Geometry.S)), spot.diag, spotCol)
                } else {
                    b.addBox(Box(floatArrayOf(x0, baseY, z0), floatArrayOf(x0 + Geometry.S, baseY + 0.18f, z0 + Geometry.S)), spotCol)
                }
            }
        }
        meshCount = upload(meshVbo, b.toArray())

        val gb = Meshes.Builder()
        val gcol = floatArrayOf(0.30f, 0.36f, 0.42f, 1f)
        val minX: Int
        val minZ: Int
        val maxX: Int
        val maxZ: Int
        if (s.pieces.isNotEmpty()) {
            minX = s.pieces.minOf { it.x } - 1
            maxX = s.pieces.maxOf { it.x } + 1
            minZ = s.pieces.minOf { it.z } - 1
            maxZ = s.pieces.maxOf { it.z } + 1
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

        // grille du niveau de construction actif, en vert
        val lb = Meshes.Builder()
        val lcol = floatArrayOf(0.48f, 0.80f, 0.25f, 1f)
        val ly = if (s.level == 0) 0.021f else Geometry.surfaceY(s.level - 1)
        for (i in minX..maxX) {
            val x = i * Geometry.S
            lb.addLine(floatArrayOf(x, ly, minZ * Geometry.S), floatArrayOf(x, ly, (maxZ + 1) * Geometry.S), lcol)
        }
        for (j in minZ..maxZ) {
            val z = j * Geometry.S
            lb.addLine(floatArrayOf(minX * Geometry.S, ly, z), floatArrayOf((maxX + 1) * Geometry.S, ly, z), lcol)
        }
        levelGridCount = upload(levelGridVbo, lb.toArray())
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
        private const val VS_SKY = """#version 300 es
            layout(location=0) in vec2 aPos;
            out float vY;
            void main() {
                vY = aPos.y;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """
        private const val FS_SKY = """#version 300 es
            precision mediump float;
            in float vY;
            out vec4 frag;
            void main() {
                vec3 zenith = vec3(0.30, 0.52, 0.78);
                vec3 horizon = vec3(0.76, 0.86, 0.95);
                float t = clamp(vY * 0.5 + 0.5, 0.0, 1.0);
                frag = vec4(mix(horizon, zenith, t), 1.0);
            }
        """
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
