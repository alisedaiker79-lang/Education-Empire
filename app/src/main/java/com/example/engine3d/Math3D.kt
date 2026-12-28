package com.example.engine3d

import android.opengl.Matrix
import kotlin.math.abs

object Math3D {
    fun screenPointToGroundPlane(
        touchX: Float,
        touchY: Float,
        viewWidth: Int,
        viewHeight: Int,
        viewMatrix: FloatArray,
        projMatrix: FloatArray
    ): Pair<Float, Float>? {
        if (viewWidth <= 0 || viewHeight <= 0) return null
        val vp = FloatArray(16)
        val invVp = FloatArray(16)
        Matrix.multiplyMM(vp, 0, projMatrix, 0, viewMatrix, 0)
        if (!Matrix.invertM(invVp, 0, vp, 0)) return null

        val ndcX = (2f * touchX) / viewWidth - 1f
        val ndcY = 1f - (2f * touchY) / viewHeight

        val nearWorld = FloatArray(4)
        val farWorld = FloatArray(4)
        Matrix.multiplyMV(nearWorld, 0, invVp, 0, floatArrayOf(ndcX, ndcY, -1f, 1f), 0)
        Matrix.multiplyMV(farWorld, 0, invVp, 0, floatArrayOf(ndcX, ndcY, 1f, 1f), 0)

        if (abs(nearWorld[3]) < 1e-6f || abs(farWorld[3]) < 1e-6f) return null
        val nx = nearWorld[0] / nearWorld[3]
        val ny = nearWorld[1] / nearWorld[3]
        val nz = nearWorld[2] / nearWorld[3]

        val fx = farWorld[0] / farWorld[3]
        val fy = farWorld[1] / farWorld[3]
        val fz = farWorld[2] / farWorld[3]

        val dirX = fx - nx
        val dirY = fy - ny
        val dirZ = fz - nz

        if (abs(dirY) < 1e-5f) return null
        val t = -ny / dirY
        if (t < 0f) return null

        val hitX = nx + dirX * t
        val hitZ = nz + dirZ * t
        return hitX to hitZ
    }
}
