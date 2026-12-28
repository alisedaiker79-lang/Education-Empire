package com.example.engine3d

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class MeshBuffer(
    val vertexBuffer: FloatBuffer,
    val normalBuffer: FloatBuffer,
    val vertexCount: Int
)

object MeshBuilder {

    private fun toFloatBuffer(data: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
    }

    /** Unit box centered on X/Z from -0.5..0.5, sitting on Y = 0..1 */
    fun createUnitBox(): MeshBuffer {
        val verts = mutableListOf<Float>()
        val norms = mutableListOf<Float>()

        fun addQuad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            verts.addAll(listOf(x0, y0, z0, x1, y1, z1, x2, y2, z2, x0, y0, z0, x2, y2, z2, x3, y3, z3))
            repeat(6) { norms.addAll(listOf(nx, ny, nz)) }
        }

        // Front (+Z)
        addQuad(-0.5f, 0f, 0.5f, 0.5f, 0f, 0.5f, 0.5f, 1f, 0.5f, -0.5f, 1f, 0.5f, 0f, 0f, 1f)
        // Back (-Z)
        addQuad(0.5f, 0f, -0.5f, -0.5f, 0f, -0.5f, -0.5f, 1f, -0.5f, 0.5f, 1f, -0.5f, 0f, 0f, -1f)
        // Left (-X)
        addQuad(-0.5f, 0f, -0.5f, -0.5f, 0f, 0.5f, -0.5f, 1f, 0.5f, -0.5f, 1f, -0.5f, -1f, 0f, 0f)
        // Right (+X)
        addQuad(0.5f, 0f, 0.5f, 0.5f, 0f, -0.5f, 0.5f, 1f, -0.5f, 0.5f, 1f, 0.5f, 1f, 0f, 0f)
        // Top (+Y)
        addQuad(-0.5f, 1f, 0.5f, 0.5f, 1f, 0.5f, 0.5f, 1f, -0.5f, -0.5f, 1f, -0.5f, 0f, 1f, 0f)
        // Bottom (-Y)
        addQuad(-0.5f, 0f, -0.5f, 0.5f, 0f, -0.5f, 0.5f, 0f, 0.5f, -0.5f, 0f, 0.5f, 0f, -1f, 0f)

        return MeshBuffer(
            toFloatBuffer(verts.toFloatArray()),
            toFloatBuffer(norms.toFloatArray()),
            verts.size / 3
        )
    }

    /** Unit gable/pitched roof sitting on Y = 0..1 */
    fun createPitchedRoof(): MeshBuffer {
        val verts = mutableListOf<Float>()
        val norms = mutableListOf<Float>()

        fun addTri(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            verts.addAll(listOf(x0, y0, z0, x1, y1, z1, x2, y2, z2))
            repeat(3) { norms.addAll(listOf(nx, ny, nz)) }
        }

        // Ridge runs along X axis from -0.55 to 0.55
        val rx = 0.54f
        val rz = 0.56f
        // Front slope (+Z)
        addTri(-rx, 0f, rz, rx, 0f, rz, rx, 1f, 0f, 0f, 0.55f, 0.84f)
        addTri(-rx, 0f, rz, rx, 1f, 0f, -rx, 1f, 0f, 0f, 0.55f, 0.84f)
        // Back slope (-Z)
        addTri(rx, 0f, -rz, -rx, 0f, -rz, -rx, 1f, 0f, 0f, 0.55f, -0.84f)
        addTri(rx, 0f, -rz, -rx, 1f, 0f, rx, 1f, 0f, 0f, 0.55f, -0.84f)
        // Left gable (-X)
        addTri(-rx, 0f, -rz, -rx, 0f, rz, -rx, 1f, 0f, -1f, 0f, 0f)
        // Right gable (+X)
        addTri(rx, 0f, rz, rx, 0f, -rz, rx, 1f, 0f, 1f, 0f, 0f)

        return MeshBuffer(
            toFloatBuffer(verts.toFloatArray()),
            toFloatBuffer(norms.toFloatArray()),
            verts.size / 3
        )
    }

    /** Unit pyramid / dome approximation for trees, observatory domes, spires */
    fun createDome(segments: Int = 14, rings: Int = 6): MeshBuffer {
        val verts = mutableListOf<Float>()
        val norms = mutableListOf<Float>()
        for (r in 0 until rings) {
            val phi0 = (r.toFloat() / rings) * (PI / 2.0)
            val phi1 = ((r + 1).toFloat() / rings) * (PI / 2.0)
            val y0 = sin(phi0).toFloat()
            val y1 = sin(phi1).toFloat()
            val rad0 = cos(phi0).toFloat() * 0.5f
            val rad1 = cos(phi1).toFloat() * 0.5f

            for (s in 0 until segments) {
                val th0 = (s.toFloat() / segments) * (2.0 * PI)
                val th1 = ((s + 1).toFloat() / segments) * (2.0 * PI)
                val c0 = cos(th0).toFloat(); val s0 = sin(th0).toFloat()
                val c1 = cos(th1).toFloat(); val s1 = sin(th1).toFloat()

                val p00 = floatArrayOf(c0 * rad0, y0, s0 * rad0)
                val p10 = floatArrayOf(c1 * rad0, y0, s1 * rad0)
                val p11 = floatArrayOf(c1 * rad1, y1, s1 * rad1)
                val p01 = floatArrayOf(c0 * rad1, y1, s0 * rad1)

                verts.addAll(listOf(p00[0], p00[1], p00[2], p10[0], p10[1], p10[2], p11[0], p11[1], p11[2]))
                norms.addAll(listOf(c0 * cos(phi0).toFloat(), y0, s0 * cos(phi0).toFloat()))
                norms.addAll(listOf(c1 * cos(phi0).toFloat(), y0, s1 * cos(phi0).toFloat()))
                norms.addAll(listOf(c1 * cos(phi1).toFloat(), y1, s1 * cos(phi1).toFloat()))

                verts.addAll(listOf(p00[0], p00[1], p00[2], p11[0], p11[1], p11[2], p01[0], p01[1], p01[2]))
                norms.addAll(listOf(c0 * cos(phi0).toFloat(), y0, s0 * cos(phi0).toFloat()))
                norms.addAll(listOf(c1 * cos(phi1).toFloat(), y1, s1 * cos(phi1).toFloat()))
                norms.addAll(listOf(c0 * cos(phi1).toFloat(), y1, s0 * cos(phi1).toFloat()))
            }
        }
        return MeshBuffer(
            toFloatBuffer(verts.toFloatArray()),
            toFloatBuffer(norms.toFloatArray()),
            verts.size / 3
        )
    }

    /** Flat unit quad on Y=0 facing up (+Y) */
    fun createGroundQuad(): MeshBuffer {
        val verts = floatArrayOf(
            -0.5f, 0f, -0.5f,
            -0.5f, 0f, 0.5f,
            0.5f, 0f, 0.5f,
            -0.5f, 0f, -0.5f,
            0.5f, 0f, 0.5f,
            0.5f, 0f, -0.5f
        )
        val norms = floatArrayOf(
            0f, 1f, 0f,
            0f, 1f, 0f,
            0f, 1f, 0f,
            0f, 1f, 0f,
            0f, 1f, 0f,
            0f, 1f, 0f
        )
        return MeshBuffer(toFloatBuffer(verts), toFloatBuffer(norms), 6)
    }
}
